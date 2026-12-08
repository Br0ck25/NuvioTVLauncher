package com.nuvio.tv.livetv.data

import android.content.Context
import android.util.Log
import com.nuvio.tv.R
import com.nuvio.tv.livetv.model.LiveTvLoadReport as LIVE_REPORT
import com.nuvio.tv.livetv.model.PlaylistSource
import java.io.BufferedInputStream
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.GZIPInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.Request

import com.nuvio.tv.livetv.data.LiveTvRepository.Companion.DEFAULT_UA
import com.nuvio.tv.livetv.data.LiveTvRepository.Companion.GUIDE_AGENT_RETRY_CODES
import com.nuvio.tv.livetv.data.LiveTvRepository.Companion.PLAYER_UA
import com.nuvio.tv.livetv.data.LiveTvRepository.Companion.TAG
import com.nuvio.tv.livetv.data.LiveTvRepository.EpgTarget
import com.nuvio.tv.livetv.data.LiveTvRepository.HttpStatusException
import com.nuvio.tv.livetv.data.LiveTvRepository.NotAPlaylistException
import com.nuvio.tv.livetv.data.LiveTvRepository.ProgressInputStream

/**
 * Downloads [url] to [target]. Returns false when nothing changed: the server said "not
 * modified" (we send the ETag / Last-Modified from last time), or the new file is identical.
 * Unchanged files skip the re-reading and re-matching that follows a download.
 */
internal suspend fun LiveTvRepository.download(
    url: String,
    target: File,
    userAgent: String,
    progressLabel: ((Context) -> String)? = null,
    /** Ask for the whole file, not "only if changed" (Update now: a cache that wrongly
     *  answers "not changed" otherwise keeps an old guide forever). */
    full: Boolean = false,
    /** Name for the Start-Up Report line saying what came back (guides only). */
    reportAs: String? = null,
    /** M3U links: refuse (with [NotAPlaylistException]) a reply that is clearly not a
     *  channel list, like a video or web page, or a "forbidden" answer, without saving it. */
    checkPlaylist: Boolean = false
): Boolean = withContext(Dispatchers.IO) {
    require(url.isNotBlank()) { "No URL set" }
    target.parentFile?.mkdirs()
    val meta = File(target.parentFile, target.name + ".meta")
    val (etag, lastModified) = if (!full && target.exists() && meta.exists()) {
        meta.readLines().let { it.getOrNull(0).orEmpty() to it.getOrNull(1).orEmpty() }
    } else "" to ""
    val request = Request.Builder()
        .url(url)
        .header("User-Agent", userAgent.ifBlank { DEFAULT_UA })
        .apply {
            if (etag.isNotBlank()) header("If-None-Match", etag)
            if (lastModified.isNotBlank()) header("If-Modified-Since", lastModified)
        }
        .build()
    (if (reportAs != null) guideHttp else http).newCall(request).execute().use { response ->
        if (response.code == 304 && target.exists()) {
            DownloadContent.touch(target) // checked again after the usual interval
            reportAs?.let { LIVE_REPORT.add("Guide \"$it\": server said not changed since last time; kept the copy we have") }
            return@withContext false
        }
        if (checkPlaylist && (response.code == 403 || response.code == 406)) {
            throw NotAPlaylistException("an error (${httpError(response.code)})")
        }
        if (!response.isSuccessful) throw HttpStatusException(response.code, httpError(response.code))
        val body = response.body ?: error("Empty response")
        val tmp = File(target.parentFile, target.name + ".tmp")
        // With a label: how much has come in so far, so a big download doesn't look frozen.
        val total = body.contentLength().takeIf { it > 0 }
        var downloadedDecoded: String? = null
        // A download cut off part-way (connection lost, storage full) must not leave its
        // half-written file behind: guides are often 50–200 MB. The copy from before stays.
        try {
            body.byteStream().use { raw ->
                // Saved zipped: guide files (XMLTV) and big playlists shrink to about a tenth,
                // and plain guides of several hundred MB made the app take up close to 1 GB.
                // Ones that already arrive zipped (.xml.gz) are kept as they are.
                val input = BufferedInputStream(raw, 64 * 1024)
                if (checkPlaylist) notAPlaylist(input)?.let { throw NotAPlaylistException(it) }
                input.mark(2)
                val alreadyZipped = input.read() == 0x1f && input.read() == 0x8b
                input.reset()
                // Plain responses are already passing through the copy loop: remember
                // decoded content without unzipping the saved copy again afterward.
                val decodedDigest = if (alreadyZipped) null else MessageDigest.getInstance("MD5")
                val fileOut = tmp.outputStream()
                (if (alreadyZipped) fileOut else fastGzip(fileOut)).use { out ->
                    val buf = ByteArray(64 * 1024)
                    var read = 0L
                    var shownAt = 0L
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        decodedDigest?.update(buf, 0, n)
                        read += n
                        if (progressLabel != null) {
                            val now = System.currentTimeMillis()
                            if (now - shownAt > 750) {
                                shownAt = now
                                setStatus(loading = true, message = downloadProgressMessage(progressLabel, read, total))
                            }
                        }
                    }
                }
                downloadedDecoded = decodedDigest?.let { DownloadContent.fingerprint(it) }
            }
        } catch (e: Throwable) {
            tmp.delete()
            throw e
        }
        if (tmp.length() == 0L) {
            tmp.delete()
            error("Empty response")
        }
        val comparison = try { DownloadContent.compare(target, tmp, downloadedDecoded) }
        catch (error: Throwable) { tmp.delete(); throw error }
        fun rememberResponse() { runCatching {
            meta.writeText(response.header("ETag").orEmpty() + "\n" + response.header("Last-Modified").orEmpty())
        } }
        val serverDate = response.header("Last-Modified")?.let { " (server's date: $it)" }.orEmpty()
        if (comparison.same) {
            tmp.delete()
            if (comparison.decodedFingerprint != null && DownloadContent.cached(target) == null) {
                DownloadContent.remember(target, comparison.decodedFingerprint)
            }
            DownloadContent.touch(target)
            rememberResponse()
            reportAs?.let { LIVE_REPORT.add("Guide \"$it\": downloaded ${sizeLabel(target.length())} zipped, same as the copy we had$serverDate") }
            return@withContext false
        }
        reportAs?.let { LIVE_REPORT.add("Guide \"$it\": downloaded, new copy ${sizeLabel(tmp.length())} zipped$serverDate") }
        if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
        }
        markChanged(target)
        DownloadContent.remember(target, comparison.decodedFingerprint)
        rememberResponse()
        true
    }
}

/**
 * Downloads a guide. With no user agent typed in for it (or its playlist): if the server
 * turns the app's default (browser-style) user agent away, as some guide providers do to keep
 * out web scrapers (often with a 404), it's asked again as a media player (VLC), like other
 * IPTV apps. The one that worked is remembered for that guide on this TV.
 */
internal suspend fun LiveTvRepository.downloadGuide(target: EpgTarget, file: File, full: Boolean): Boolean {
    // A country guide from the fill-in database: kept up to date by its sha256, not by the
    // guide's own address.
    target.fallbackCountry?.let { code ->
        val changed = CountryGuides.refresh(http, code, file)
        if (changed) { markChanged(file); LIVE_REPORT.add("Fill-in guide ${code.uppercase(java.util.Locale.ROOT)}: updated") }
        return changed
    }
    // A guide file sent from a phone: the new file (when one came) becomes this guide's copy.
    if (GuideUploads.isUpload(target.url)) {
        GuideUploads.init(context.filesDir)
        val pending = GuideUploads.pending(GuideUploads.idOf(target.url))
        if (pending != null) {
            file.delete()
            if (!pending.renameTo(file)) { pending.copyTo(file, overwrite = true); pending.delete() }
            markChanged(file)
            LIVE_REPORT.add("Guide \"${target.name}\": the file sent from the phone (${sizeLabel(file.length())} zipped) is in")
            return true
        }
        if (file.exists()) return false
        error(context.getString(R.string.iptv_guide_file_other_device))
    }
    val label: (Context) -> String = { localized -> localized.getString(R.string.iptv_repository_status_downloading_guide_label, target.name) }
    if (!target.autoAgent) return download(target.url, file, target.userAgent, progressLabel = label, full = full, reportAs = target.name)
    val first = target.userAgent.ifBlank { DEFAULT_UA }
    val second = if (first == PLAYER_UA) DEFAULT_UA else PLAYER_UA
    fun nameOf(ua: String) = if (ua == PLAYER_UA) "a media-player user agent (VLC)" else "the app's default user agent"
    val refused = try {
        return download(target.url, file, first, progressLabel = label, full = full, reportAs = target.name)
    } catch (e: HttpStatusException) {
        if (e.code !in GUIDE_AGENT_RETRY_CODES) throw e
        e
    }
    LIVE_REPORT.add("Guide \"${target.name}\": ${nameOf(first)} got HTTP ${refused.code}; trying ${nameOf(second)}")
    val changed = try {
        download(target.url, file, second, progressLabel = label, full = true, reportAs = target.name)
    } catch (e: HttpStatusException) {
        throw HttpStatusException(e.code, httpError(e.code) + ". If this guide's provider asks for a specific user agent, enter it in the guide's settings.")
    }
    LIVE_REPORT.add("Guide \"${target.name}\": loaded with ${nameOf(second)}" + if (target.sourceId != null) "; using it for this guide from now on" else "")
    target.sourceId?.let { id ->
        val remember = if (second == DEFAULT_UA) "" else second
        prefs.updateEpgSources { list -> list.map { if (it.id == id) it.copy(fallbackUserAgent = remember) else it } }
    }
    return changed
}

/**
 * Downloads an M3U link. With no user agent set for it: if the link answers the app's
 * default (browser-style) user agent with a video, web page or "forbidden" instead of
 * channels, it's asked again as a media player (VLC), like other IPTV apps. The one that
 * worked is remembered for this playlist (and used for its channels and guide), and
 * checked again the same way whenever it stops working.
 */
internal suspend fun LiveTvRepository.downloadM3u(
    pl: PlaylistSource,
    file: File,
    /** Update now / a newly added or edited playlist: ask for the whole file, not "only if
     *  changed". A server or cache that wrongly answers "not changed" otherwise keeps an old
     *  copy of the playlist (groups removed at the provider stay) however often it's updated. */
    full: Boolean = false
): Boolean {
    val label: (Context) -> String = { localized -> localized.getString(R.string.iptv_repository_status_downloading_playlist_label, pl.name) }
    val url = pl.resolvedUrl()
    if (pl.userAgent.isNotBlank()) return download(url, file, pl.userAgent, progressLabel = label, full = full)
    val first = pl.fallbackUserAgent.ifBlank { DEFAULT_UA }
    val second = if (first == DEFAULT_UA) PLAYER_UA else DEFAULT_UA
    fun nameOf(ua: String) = if (ua == DEFAULT_UA) "the app's default user agent" else "a media-player user agent (VLC)"
    val firstProblem = try {
        return download(url, file, first, progressLabel = label, full = full, checkPlaylist = true)
    } catch (e: NotAPlaylistException) {
        e.what
    }
    LIVE_REPORT.add("Playlist \"${pl.name}\": ${nameOf(first)} got $firstProblem, not channels; trying ${nameOf(second)}")
    val changed = try {
        download(url, file, second, progressLabel = label, full = true, checkPlaylist = true)
    } catch (e: NotAPlaylistException) {
        error("The link sent $firstProblem instead of a channel list. If the provider asks for a specific user agent, enter it in this playlist's settings.")
    }
    val remember = if (second == DEFAULT_UA) "" else second
    prefs.updatePlaylists { list -> list.map { if (it.id == pl.id) it.copy(fallbackUserAgent = remember) else it } }
    LIVE_REPORT.add("Playlist \"${pl.name}\": loaded with ${nameOf(second)}; using it for this playlist from now on")
    // Its channels' user agent changed too, so they're rebuilt even if the list is the same.
    return changed || remember != pl.fallbackUserAgent
}

/**
 * Looks at the start of a download (left unread) and says what it is when it's clearly not
 * an M3U: a video or other binary file, or a web page. Anything else, including lists
 * without the usual header, is let through as before.
 */
internal fun LiveTvRepository.notAPlaylist(input: BufferedInputStream): String? {
    val peekSize = 16 * 1024
    input.mark(peekSize + 1)
    val raw = ByteArray(peekSize)
    var n = 0
    while (n < peekSize) {
        val r = input.read(raw, n, peekSize - n)
        if (r < 0) break
        n += r
    }
    input.reset()
    if (n == 0) return null // empty: reported as an empty response as before
    var bytes = raw.copyOf(n)
    if (n >= 2 && (bytes[0].toInt() and 0xff) == 0x1f && (bytes[1].toInt() and 0xff) == 0x8b) {
        // Zipped: look at what's inside (as much as unzips from the part we have).
        val out = java.io.ByteArrayOutputStream()
        runCatching {
            java.util.zip.GZIPInputStream(java.io.ByteArrayInputStream(bytes)).use { z ->
                val buf = ByteArray(4096)
                while (out.size() < peekSize) {
                    val r = z.read(buf)
                    if (r < 0) break
                    out.write(buf, 0, r)
                }
            }
        }
        bytes = out.toByteArray()
        if (bytes.isEmpty()) return null
    }
    val text = String(bytes, Charsets.UTF_8)
    if (text.contains("#EXTM3U", ignoreCase = true) || text.contains("#EXTINF", ignoreCase = true)) return null
    val binary = bytes.take(1024).any { val c = it.toInt() and 0xff; c == 0 || c < 0x09 }
    if (binary) return "a video or other file"
    if (text.trimStart('\uFEFF', ' ', '\t', '\r', '\n').startsWith("<")) return "a web page"
    return null
}

/**
 * When a downloaded file last really changed. The saved channel list and guide are checked
 * against this, not the file's date: the date is also bumped every time an update finds
 * nothing new, which used to make every restart re-read all playlists and guides.
 */
internal fun LiveTvRepository.stampFile(f: File) = File(f.parentFile, f.name + ".stamp")

internal fun LiveTvRepository.contentStamp(f: File): String =
    runCatching { stampFile(f).readText().trim() }.getOrNull()?.takeIf { it.isNotEmpty() }
        ?: "${f.length()}"

internal fun LiveTvRepository.markChanged(f: File) {
    runCatching {
        val previous = stampFile(f).takeIf { it.exists() }?.readText()?.trim()?.toLongOrNull() ?: 0L
        stampFile(f).writeText(maxOf(System.currentTimeMillis(), previous + 1).toString())
    }
}

/**
 * Same content once unzipped. A saved copy is zipped to save space after each update, so a
 * fresh plain download never matched it byte for byte: a playlist that hadn't changed at all
 * was reported as "new content" at every start, redoing every guide and the Sports search.
 */
internal fun LiveTvRepository.sameDecoded(a: File, b: File): Boolean = runCatching {
    fun digest(f: File): ByteArray {
        val md = java.security.MessageDigest.getInstance("MD5")
        openMaybeGzip(f).use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest()
    }
    digest(a).contentEquals(digest(b))
}.getOrDefault(false)

// ---------------------------------------------------------------- Xtream Codes API

/** The start of a (possibly gzipped) download, as text: enough to read a guide's first times. */
internal fun LiveTvRepository.firstBytes(url: String, userAgent: String, max: Int): String {
    val request = Request.Builder().url(url).header("User-Agent", userAgent).build()
    http.newCall(request).execute().use { response ->
        if (!response.isSuccessful) error(httpError(response.code))
        val body = response.body ?: error("Empty response")
        var input: java.io.InputStream = java.io.BufferedInputStream(body.byteStream())
        input.mark(2)
        val b0 = input.read(); val b1 = input.read()
        input.reset()
        if (b0 == 0x1f && b1 == 0x8b) input = java.util.zip.GZIPInputStream(input)
        val buf = ByteArray(max)
        var n = 0
        while (n < max) {
            val r = input.read(buf, n, max - n)
            if (r < 0) break
            n += r
        }
        return String(buf, 0, n, Charsets.UTF_8)
    }
}

internal fun LiveTvRepository.getText(url: String, userAgent: String): String {
    val request = Request.Builder().url(url).header("User-Agent", userAgent.ifBlank { DEFAULT_UA }).build()
    http.newCall(request).execute().use { response ->
        if (!response.isSuccessful) error(httpError(response.code))
        return response.body?.string() ?: error("Empty response")
    }
}

/** Plain-English reasons for the HTTP errors people actually hit. */
internal fun LiveTvRepository.httpError(code: Int): String = when (code) {
    401, 403 -> "HTTP $code: the provider refused the request (wrong login, or it blocks this app; try setting a user agent)"
    404 -> "HTTP 404: nothing at that address (check the server, port and link)"
    429 -> "HTTP 429: too many requests, try again in a few minutes"
    // Not standard codes: Xtream panels use these when an account is over its connection
    // limit, expired, or blocked for the moment.
    456, 458, 461 -> "HTTP $code: the provider refused this login for now (too many connections, expired, or blocked). Close other apps using it and try again later."
    502, 503, 504, 520, 521, 522, 523, 524 -> "HTTP $code: the provider's server didn't respond, try again later"
    884 -> "HTTP 884: the provider blocked this app (try setting a user agent)"
    else -> "HTTP $code"
}

/** A zip stream at the fastest setting: a TV box's processor matters more than the last few MB. */
internal fun LiveTvRepository.fastGzip(out: java.io.OutputStream): java.io.OutputStream =
    object : java.util.zip.GZIPOutputStream(java.io.BufferedOutputStream(out, 64 * 1024), 64 * 1024) {
        init { def.setLevel(java.util.zip.Deflater.BEST_SPEED) }
    }

/**
 * Zips a saved guide or playlist that isn't zipped yet. Its "last changed" stamp is kept, so
 * this doesn't count as new content (the saved guide is read again once, as its size changed).
 */
internal fun LiveTvRepository.zipInPlace(file: File) {
    runCatching {
        if (!file.exists() || file.length() < 1024 * 1024) return
        val zipped = file.inputStream().use { val a = it.read(); val b = it.read(); a == 0x1f && b == 0x8b }
        if (zipped) return
        val tmp = File(file.parentFile, file.name + ".zip.tmp")
        val decodedDigest = MessageDigest.getInstance("MD5")
        java.security.DigestInputStream(file.inputStream(), decodedDigest).use { input -> fastGzip(tmp.outputStream()).use { out -> input.copyTo(out, 64 * 1024) } }
        val modified = file.lastModified()
        if (!stampFile(file).exists()) markChanged(file)
        if (!tmp.renameTo(file)) { tmp.copyTo(file, overwrite = true); tmp.delete() }
        file.setLastModified(modified)
        DownloadContent.remember(file, DownloadContent.fingerprint(decodedDigest))
        LIVE_REPORT.add("Saved \"${file.name}\" zipped to save space")
    }.onFailure {
        runCatching { File(file.parentFile, file.name + ".zip.tmp").delete() }
        Log.w(TAG, "Couldn't zip ${file.name}", it)
    }
}

internal fun LiveTvRepository.openMaybeGzip(file: File, onProgress: ((Long) -> Unit)? = null): InputStream {
    val raw: InputStream = if (onProgress == null) file.inputStream() else ProgressInputStream(file.inputStream(), onProgress)
    val input = BufferedInputStream(raw, 64 * 1024)
    input.mark(2)
    val b1 = input.read()
    val b2 = input.read()
    input.reset()
    val decoded = if (b1 == 0x1f && b2 == 0x8b) BufferedInputStream(GZIPInputStream(input, 64 * 1024)) else input
    return if (file.name.endsWith(".xml") || file.name.endsWith(".m3u")) DownloadContent.observe(file, decoded) else decoded
}

internal fun LiveTvRepository.sizeLabel(bytes: Long): String = when {
    bytes >= 1024L * 1024 * 1024 -> String.format(java.util.Locale.US, "%.1f GB", bytes / (1024.0 * 1024 * 1024))
    bytes >= 1024L * 1024 -> String.format(java.util.Locale.US, "%.1f MB", bytes / (1024.0 * 1024))
    else -> "${bytes / 1024} KB"
}

internal fun LiveTvRepository.sha1(s: String): String =
    MessageDigest.getInstance("SHA-1").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }.take(16)
