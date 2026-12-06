package com.nuvio.tv.core.downloads

import android.net.Uri
import com.nuvio.tv.livetv.record.SmbClient
import com.nuvio.tv.livetv.record.SmbConfig
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.Executors

/**
 * A tiny HTTP server on 127.0.0.1 that serves one share's files with Range support.
 *
 * libmpv cannot open an `smb://` URI through the app's own data source, but it reads `http://`
 * with ranges happily. A download kept on the share and in a container ExoPlayer handles badly
 * (AVI, mostly) is therefore played by mpv through this: mpv asks localhost for a byte range,
 * and the bytes come off the share. Bound to loopback only, so nothing on the network can reach it.
 */
internal object SmbLoopbackServer {

    private const val CHUNK = 256 * 1024

    private val lock = Any()
    private var server: ServerSocket? = null
    private var config: SmbConfig? = null
    private val workers = Executors.newCachedThreadPool()

    /** An `http://127.0.0.1` URL that serves [relative] from the share, starting the server if needed. */
    fun urlFor(config: SmbConfig, relative: String): String {
        val port = synchronized(lock) {
            this.config = config
            ensureStarted()
        }
        return "http://127.0.0.1:$port/f/${Uri.encode(relative, "/")}"
    }

    private fun ensureStarted(): Int {
        server?.takeIf { !it.isClosed }?.let { return it.localPort }
        val socket = ServerSocket(0, 8, InetAddress.getByName("127.0.0.1"))
        server = socket
        workers.execute {
            while (!socket.isClosed) {
                val client = try {
                    socket.accept()
                } catch (_: IOException) {
                    break
                }
                workers.execute { runCatching { serve(client) } }
            }
        }
        return socket.localPort
    }

    private fun serve(client: Socket) {
        client.use { socket ->
            val input = socket.getInputStream().bufferedReader(Charsets.ISO_8859_1)
            val requestLine = input.readLine() ?: return
            val parts = requestLine.split(' ')
            if (parts.size < 2) return
            val method = parts[0]
            var rangeHeader: String? = null
            while (true) {
                val line = input.readLine() ?: break
                if (line.isEmpty()) break
                if (line.startsWith("Range:", ignoreCase = true)) rangeHeader = line.substringAfter(':').trim()
            }
            val out = socket.getOutputStream()
            val prefix = "/f/"
            val path = parts[1].substringBefore('?').takeIf { it.startsWith(prefix) }
                ?.removePrefix(prefix)?.let { Uri.decode(it) }
            val cfg = synchronized(lock) { config }
            if (path.isNullOrBlank() || cfg == null) {
                out.write("HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray())
                return
            }
            // Borrowed from the pool: opening a handle on this share costs about 1.5 s, and mpv
            // asks for a new range on every seek, so a fresh open each time was the buffering.
            val opened = android.os.SystemClock.elapsedRealtime()
            val file = SmbHandlePool.borrow(cfg, path)
            if (file == null) {
                out.write("HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray())
                return
            }
            var healthy = true
            var sent = 0L
            try {
                val total = file.length()
                var start = 0L
                var end = total - 1
                var partial = false
                rangeHeader?.takeIf { it.startsWith("bytes=", ignoreCase = true) }?.let { range ->
                    val spec = range.substringAfter('=').substringBefore(',').trim()
                    val from = spec.substringBefore('-')
                    val to = spec.substringAfter('-', "")
                    if (from.isEmpty()) {
                        // "-N": the last N bytes.
                        val last = to.toLongOrNull() ?: 0L
                        start = (total - last).coerceAtLeast(0L)
                    } else {
                        start = from.toLongOrNull() ?: 0L
                        to.toLongOrNull()?.let { end = minOf(it, total - 1) }
                    }
                    partial = true
                }
                if (start >= total) {
                    out.write(
                        ("HTTP/1.1 416 Range Not Satisfiable\r\nContent-Range: bytes */$total\r\n" +
                            "Content-Length: 0\r\nConnection: close\r\n\r\n").toByteArray()
                    )
                    return
                }
                val length = end - start + 1
                val header = buildString {
                    append(if (partial) "HTTP/1.1 206 Partial Content\r\n" else "HTTP/1.1 200 OK\r\n")
                    append("Content-Type: application/octet-stream\r\n")
                    append("Accept-Ranges: bytes\r\n")
                    append("Content-Length: $length\r\n")
                    if (partial) append("Content-Range: bytes $start-$end/$total\r\n")
                    append("Connection: close\r\n\r\n")
                }
                out.write(header.toByteArray())
                if (method.equals("HEAD", ignoreCase = true)) return
                file.seek(start)
                val buffer = ByteArray(CHUNK)
                var left = length
                while (left > 0) {
                    val read = file.read(buffer, 0, minOf(buffer.size.toLong(), left).toInt())
                    if (read <= 0) break
                    out.write(buffer, 0, read)
                    left -= read
                    sent += read
                }
                out.flush()
            } catch (error: IOException) {
                // mpv hanging up mid-range on a seek is normal; only a share error is not, and
                // either way this handle's file pointer is no use to the next request.
                healthy = false
                throw error
            } finally {
                android.util.Log.i(
                    "SMB_LOOP",
                    "range ${rangeHeader ?: "-"} sent=$sent open+first=${android.os.SystemClock.elapsedRealtime() - opened}ms healthy=$healthy"
                )
                SmbHandlePool.giveBack(cfg, path, file, reusable = healthy)
            }
        }
    }
}
