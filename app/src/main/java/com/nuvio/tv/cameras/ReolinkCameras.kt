package com.nuvio.tv.cameras

import com.nuvio.tv.ui.screens.player.PlayerPlaybackNetworking
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * The cameras behind a Reolink hub or recorder (Home Hub, NVR). They have no address of their own: the hub lists them by
 * name and plays each one as a channel, through Reolink's own HTTP API.
 */
internal object ReolinkCameras {
    private val json = Json { ignoreUnknownKeys = true }

    // A hub makes its own certificate, which no device can check. No redirects: they would carry the password along.
    private val client by lazy {
        PlayerPlaybackNetworking.trustAllPlaybackHttpClient.newBuilder()
            .connectTimeout(4, TimeUnit.SECONDS).readTimeout(8, TimeUnit.SECONDS)
            .followRedirects(false).followSslRedirects(false).build()
    }

    /**
     * The cameras of the hub or recorder at [address] (its host, and its port when [ownPort]), or null when no such hub
     * answers there. Throws [OnvifCameras.WrongLogin].
     */
    suspend fun list(address: HttpUrl, ownPort: Boolean, user: String, password: String): List<Camera>? = withContext(Dispatchers.IO) {
        val doors = listOf("https", "http").map { scheme ->
            val port = if (ownPort) address.port else HttpUrl.defaultPort(scheme)
            HttpUrl.Builder().scheme(scheme).host(address.host).port(port).addPathSegments("cgi-bin/api.cgi").build()
        }
        // Asked without the password first, so only a Reolink device is ever sent it.
        val door = coroutineScope {
            doors.map { async { it.takeIf { runCatching { ask(it, null, "GetDevInfo") }.getOrNull().isReolink() } } }.awaitAll()
        }.firstNotNullOfOrNull { it } ?: return@withContext null
        val token = readToken(ask(door, null, "Login", buildJsonObject {
            put("User", buildJsonObject { put("userName", user); put("password", password) })
        })) ?: return@withContext null
        try {
            readCameras(ask(door, token, "GetDevInfo", "GetChannelstatus", "GetNetPort"), address.host)
                ?.map { it.copy(link = OnvifCameras.withLogin(it.link, user, password)) }
        } finally {
            // A hub takes only a few logins at a time, and keeps one for an hour.
            runCatching { ask(door, token, "Logout") }
        }
    }

    /** The session's token, or null when the hub gives none for another reason than the login (too many of them, say). */
    internal fun readToken(answer: JsonArray?): String? {
        val login = answer?.firstOrNull() as? JsonObject
        login["value"]["Token"]["name"].text()?.let { return it }
        val reason = login["error"]["detail"].text().orEmpty()
        if (WRONG_LOGIN.any { it in reason }) throw OnvifCameras.WrongLogin()
        return null
    }

    /** The connected cameras in a hub's [answer], without the login in their links; null for a single camera, which ONVIF handles. */
    internal fun readCameras(answer: JsonArray?, host: String): List<Camera>? {
        fun value(command: String) = answer?.firstOrNull { it["cmd"].text() == command }["value"]
        val device = value("GetDevInfo")["DevInfo"]
        if ((device["exactType"].text() ?: device["type"].text()) == "IPC") return null
        val channels = value("GetChannelstatus")["status"] as? JsonArray ?: return null
        val ports = value("GetNetPort")["NetPort"]
        check(ports["rtspEnable"].number() != 0) { "RTSP is off" }
        val port = ports["rtspPort"].number() ?: 554
        return channels.filter { it["online"].number() == 1 }.mapNotNull { channel ->
            // Counted from 0 in the list, from 1 in the link.
            val number = (channel["channel"].number() ?: return@mapNotNull null) + 1
            val name = channel["name"].text()?.trim()?.ifEmpty { null } ?: "$host $number"
            Camera(name, "rtsp://$host:$port/Preview_%02d_main".format(java.util.Locale.ROOT, number))
        }
    }

    private fun ask(door: HttpUrl, token: String?, vararg commands: String): JsonArray? = ask(door, token, commands.toList(), null)

    private fun ask(door: HttpUrl, token: String?, command: String, details: JsonObject): JsonArray? = ask(door, token, listOf(command), details)

    private fun ask(door: HttpUrl, token: String?, commands: List<String>, details: JsonObject?): JsonArray? {
        val url = door.newBuilder().addQueryParameter("cmd", commands.first()).apply { token?.let { addQueryParameter("token", it) } }.build()
        val body = buildJsonArray {
            commands.forEach { add(buildJsonObject { put("cmd", it); put("action", 0); put("param", details ?: JsonObject(emptyMap())) }) }
        }.toString().toRequestBody("application/json".toMediaType())
        return client.newCall(Request.Builder().url(url).post(body).build()).execute().use { answer ->
            runCatching { json.parseToJsonElement(answer.body.string()) as? JsonArray }.getOrNull()
        }
    }

    private fun JsonArray?.isReolink() = this?.firstOrNull()?.let { it["cmd"] != null && it["code"] != null } == true
    private operator fun JsonElement?.get(key: String): JsonElement? = (this as? JsonObject)?.let { (it as Map<String, JsonElement>)[key] }
    private fun JsonElement?.text(): String? = (this as? JsonPrimitive)?.contentOrNull
    private fun JsonElement?.number(): Int? = (this as? JsonPrimitive)?.intOrNull

    private val WRONG_LOGIN = listOf("login failed", "password wrong", "invalid user", "locked")
}
