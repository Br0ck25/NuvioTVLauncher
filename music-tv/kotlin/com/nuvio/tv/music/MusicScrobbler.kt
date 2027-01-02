/*
 * Nuvio One by zoga2o3-ops, samde and contributors. Original source and history
 * https://github.com/zoga2o3-ops/Nuvio-One/blob/54951ad0aca957299fea1d38f13b76e08097ff60/app/src/main/java/com/nuvio/tv/music/MusicScrobbler.kt
 * Adapted for Nuvio + IPTV on 2026-12-16. See MEDIA_CREDITS.md.
 * SPDX-License-Identifier: GPL-3.0-only
 */
package com.nuvio.tv.music

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.music.bitchord.data.model.Song
import com.nuvio.tv.BuildConfig
import com.nuvio.tv.core.network.SharedHttp
import com.nuvio.tv.radio.RadioScrobble
import com.nuvio.tv.radio.RadioStation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.Request
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.math.min

/**
 * The signed-in Last.fm account. The app key and shared secret that sign requests come from the
 * build (see [BuildConfig.LASTFM_API_KEY]), so the only thing stored here is the username and the
 * session key Last.fm returned at login.
 */
data class LastFmConfig(
    val username: String = "",
    val sessionKey: String = "",
    val enabled: Boolean = false
) {
    val configured: Boolean get() = sessionKey.isNotBlank()
    val sends: Boolean get() = configured && enabled

    /** False when this build was compiled without Last.fm API credentials. */
    val available: Boolean
        get() = BuildConfig.LASTFM_API_KEY.isNotBlank() && BuildConfig.LASTFM_SECRET.isNotBlank()
}

/** A sign-in that waits to be allowed: [url] is Last.fm's page for it. */
data class LastFmSignIn(val token: String, val url: String)

/** Last.fm said no, with its own error number. */
internal class LastFmError(val code: Int, message: String) : IOException(message)

/**
 * Last.fm scrobbling for the Music section.
 *
 * The user allows the app once on Last.fm's own page ([startSignIn], [finishSignIn]); only the session key that gives is
 * stored. A track is scrobbled once it passes half its duration (or four minutes, whichever comes first) and is at least
 * 30 seconds long.
 */
class MusicScrobblerStore internal constructor(private val library: MusicRuntime) {
    private val TAG = "MusicScrobbler"
    /** Pre-encryption file; read once by [MusicSecurePreferences] and then removed. */
    private val SECURE_PREFS = "nuvio_music_lastfm_secure"
    private val KEY_USERNAME = "username"
    private val KEY_SESSION = "session_key"
    private val KEY_ENABLED = "enabled"
    private val ENDPOINT = "https://ws.audioscrobbler.com/2.0/"
    /** Last.fm's error for a token nobody has allowed yet. */
    private val NOT_ALLOWED_YET = 14

    private val _config = MutableStateFlow(LastFmConfig())
    val config: StateFlow<LastFmConfig> = _config.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob(library.job) + Dispatchers.IO)
    private val client = SharedHttp.builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private var prefs: SharedPreferences? = null
    private var started = false
    private var announcedId: String? = null
    private var scrobbledId: String? = null
    private var lastSongId: String? = null
    private var lastPositionMs = 0L

    @Synchronized
    fun init(context: Context) {
        val app = context.applicationContext
        RadioScrobble.init(app)
        library.musicListenBrainz.init(app)
        val store = MusicSecurePreferences.open(app, SECURE_PREFS)
        prefs = store
        val username = store.getString(KEY_USERNAME, "").orEmpty()
        // Older builds stored a session key without an account name. That key was signed with a
        // different app credential and can no longer be used, so don't pretend it is signed in.
        val sessionKey = store.getString(KEY_SESSION, "").orEmpty().takeIf { username.isNotBlank() }.orEmpty()
        _config.value = LastFmConfig(
            username = username,
            sessionKey = sessionKey,
            enabled = store.getBoolean(KEY_ENABLED, false)
        )
        if (sessionKey.isBlank() && store.contains(KEY_SESSION)) {
            store.edit().remove(KEY_SESSION).remove(KEY_ENABLED).apply()
        }
        if (!started) {
            started = true
            observePlayback()
        }
    }

    /** The app's Last.fm key and secret, and where it asks. A test sets its own. */
    internal var credentials = BuildConfig.LASTFM_API_KEY.trim() to BuildConfig.LASTFM_SECRET.trim()
    internal var endpoint = ENDPOINT

    /**
     * Starts a sign-in: the page on which the person allows this app on their account. Last.fm takes a typed name and
     * password only from keys it has changed by hand (error 4 for every other one), so there is no form for those.
     */
    suspend fun startSignIn(): Result<LastFmSignIn> = withContext(Dispatchers.IO) {
        val (apiKey, secret) = credentials
        if (apiKey.isBlank() || secret.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Last.fm login isn't configured for this build."))
        }
        runCatching {
            val token = JSONObject(execute(mapOf("method" to "auth.getToken", "api_key" to apiKey), secret)).getString("token")
            LastFmSignIn(token, "https://www.last.fm/api/auth/?api_key=$apiKey&token=$token")
        }
    }

    /**
     * Signs in and turns scrobbling on once [token] was allowed: the account's name, or null while it wasn't yet (or
     * Last.fm couldn't be reached just now). Fails when the token can't be used any more.
     */
    suspend fun finishSignIn(context: Context, token: String): Result<String?> = withContext(Dispatchers.IO) {
        val (apiKey, secret) = credentials
        try {
            val body = execute(mapOf("method" to "auth.getSession", "api_key" to apiKey, "token" to token), secret)
            val session = JSONObject(body).getJSONObject("session")
            val account = session.getString("name")
            saveSession(context, account, session.getString("key"), enabled = true)
            Result.success(account)
        } catch (e: LastFmError) {
            if (e.code == NOT_ALLOWED_YET) Result.success(null) else Result.failure(e)
        } catch (e: IOException) {
            Result.success(null)
        } catch (e: JSONException) {
            Result.failure(e)
        }
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        if (enabled && !_config.value.configured) return
        init(context)
        val updated = _config.value.copy(enabled = enabled)
        _config.value = updated
        prefs?.edit()
            ?.putBoolean(KEY_ENABLED, enabled)
            ?.apply()
        announcedId = null
        scrobbledId = null
    }

    fun logout(context: Context) {
        init(context)
        _config.value = LastFmConfig()
        prefs?.edit()?.clear()?.apply()
        announcedId = null
        scrobbledId = null
    }

    private fun saveSession(context: Context, username: String, sessionKey: String, enabled: Boolean) {
        init(context)
        val updated = LastFmConfig(
            username = username,
            sessionKey = sessionKey,
            enabled = enabled
        )
        _config.value = updated
        prefs?.edit()
            ?.putString(KEY_USERNAME, updated.username)
            ?.putString(KEY_SESSION, updated.sessionKey)
            ?.putBoolean(KEY_ENABLED, updated.enabled)
            ?.apply()
        announcedId = null
        scrobbledId = null
    }

    private fun observePlayback() {
        scope.launch {
            MusicPlayer.state.collect { state ->
                val config = _config.value
                if (!config.sends && !library.musicListenBrainz.config.value.sends) return@collect
                // Radio sends its songs itself (RadioScrobble), when that is on.
                val song = state.song?.takeUnless(RadioStation::isRadio) ?: return@collect
                if (song.videoId != lastSongId) {
                    lastSongId = song.videoId
                    lastPositionMs = 0L
                    announcedId = null
                    scrobbledId = null
                }
                if (state.positionMs + 5_000L < lastPositionMs) {
                    // A manual seek to the top (or repeat-one) is a fresh listen.
                    announcedId = null
                    scrobbledId = null
                }
                lastPositionMs = state.positionMs
                if (state.isPlaying && announcedId != song.videoId) {
                    announcedId = song.videoId
                    scrobbledId = null
                    if (config.sends) updateNowPlaying(config, song)
                    library.musicListenBrainz.nowPlaying(song)
                }
                if (scrobbledId == song.videoId || !state.isPlaying) return@collect
                val duration = state.durationMs
                if (duration < 30_000L) return@collect
                val threshold = min(duration / 2L, 4 * 60_000L)
                if (state.positionMs >= threshold) {
                    scrobbledId = song.videoId
                    if (config.sends) scrobble(config, song, duration)
                    library.musicListenBrainz.listened(song, (System.currentTimeMillis() - state.positionMs) / 1000L, duration)
                }
            }
        }
    }

    private fun updateNowPlaying(config: LastFmConfig, song: Song) {
        val params = linkedMapOf(
            "method" to "track.updateNowPlaying",
            "api_key" to BuildConfig.LASTFM_API_KEY,
            "sk" to config.sessionKey,
            "artist" to song.artist,
            "track" to song.title
        )
        song.albumName?.takeIf { it.isNotBlank() }?.let { params["album"] = it }
        song.trackNumber?.let { params["trackNumber"] = it.toString() }
        post(params)
    }

    private fun scrobble(config: LastFmConfig, song: Song, durationMs: Long) {
        val params = linkedMapOf(
            "method" to "track.scrobble",
            "api_key" to BuildConfig.LASTFM_API_KEY,
            "sk" to config.sessionKey,
            "artist" to song.artist,
            "track" to song.title,
            "timestamp" to (System.currentTimeMillis() / 1000L).toString(),
            "duration" to (durationMs / 1000L).coerceAtLeast(1L).toString()
        )
        song.albumName?.takeIf { it.isNotBlank() }?.let { params["album"] = it }
        song.trackNumber?.let { params["trackNumber"] = it.toString() }
        post(params)
    }

    /** A song a radio station says is on air now (RadioScrobble checks it's worth sending). */
    internal fun radioNowPlaying(artist: String, title: String) {
        val config = _config.value
        if (config.enabled && config.configured) updateNowPlaying(config, radioSong(artist, title))
        library.musicListenBrainz.nowPlaying(radioSong(artist, title))
    }

    /** A song a radio station named, heard from [startedAtSec] for [durationMs]. */
    internal fun radioScrobble(artist: String, title: String, startedAtSec: Long, durationMs: Long) {
        library.musicListenBrainz.listened(radioSong(artist, title), startedAtSec, durationMs)
        val config = _config.value
        if (!config.sends) return
        post(linkedMapOf(
            "method" to "track.scrobble",
            "api_key" to BuildConfig.LASTFM_API_KEY,
            "sk" to config.sessionKey,
            "artist" to artist,
            "track" to title,
            "timestamp" to startedAtSec.toString(),
            "duration" to (durationMs / 1000L).coerceAtLeast(1L).toString()
        ))
    }

    private fun radioSong(artist: String, title: String) = Song(videoId = "", title = title, artist = artist, thumbnailUrl = null)

    private fun post(params: Map<String, String>) {
        val secret = BuildConfig.LASTFM_SECRET
        if (secret.isBlank()) return
        runCatching { execute(params, secret) }
            .onFailure { Log.w(TAG, "${params["method"]} failed: ${it.message}") }
    }

    /**
     * Sends one signed call and returns its body.
     *
     * Last.fm reports failures inside a 200 response as `{"error":..,"message":..}`, so those are
     * turned into exceptions to keep both login errors and scrobble logs readable.
     */
    private fun execute(params: Map<String, String>, secret: String): String {
        val signed = params.toMutableMap()
        signed["api_sig"] = signature(params, secret)
        val form = FormBody.Builder().apply {
            signed.forEach { (key, value) -> add(key, value) }
            add("format", "json")
        }.build()
        val request = Request.Builder()
            .url(endpoint)
            .post(form)
            .header("User-Agent", "NuvioOne/1.0")
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            // Last.fm reports credential failures as HTTP 403 with an error object in the body;
            // read that first so the TV shows "Authentication Failed" rather than just "HTTP 403".
            if (body.contains("\"error\"")) {
                val error = runCatching { JSONObject(body) }.getOrNull()
                val message = error?.optString("message").orEmpty()
                    .ifBlank { "Last.fm rejected the request." }
                throw LastFmError(error?.optInt("error") ?: 0, message)
            }
            if (!response.isSuccessful) {
                throw IOException("Last.fm returned HTTP ${response.code}.")
            }
            return body
        }
    }

    /**
     * Last.fm's signature is MD5 over the alphabetically sorted `key + value` pairs followed by
     * the shared secret. The `format` and `callback` keys are never part of it.
     */
    internal fun signature(params: Map<String, String>, secret: String): String {
        val raw = params.toSortedMap().entries.joinToString("") { (key, value) -> key + value } +
            secret
        return MessageDigest.getInstance("MD5")
            .digest(raw.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }
}
