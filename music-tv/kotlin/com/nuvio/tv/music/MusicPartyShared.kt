package com.nuvio.tv.music

import android.util.Log
import com.music.bitchord.data.model.Song
import com.nuvio.tv.music.spotifyweb.SharedTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * The party's playlist in the host's Spotify. Guests join it by [link] and add songs there, which go into the TV's queue;
 * songs added here, and those that play, go into the playlist, so it is a record of the night afterwards.
 * Main thread, as the player is.
 */
internal class MusicPartyShared(
    private val spotify: Remote,
    private val queue: Flow<Queue>,
    /** Puts a guest's song in the queue; false when it can't be now, and is asked again. */
    private val addToQueue: suspend (Song, String) -> Boolean
) {
    /** What the party needs from the host's Spotify. */
    interface Remote {
        suspend fun create(): String
        suspend fun invitation(playlist: String): String
        suspend fun add(playlist: String, track: String)
        suspend fun tracks(playlist: String): List<SharedTrack>
        /** The Spotify id of [song], or null when Spotify doesn't have it. */
        suspend fun find(song: Song): String?
        /** The YouTube Music song of a Spotify one, or null when there is none. */
        suspend fun match(track: SharedTrack): Song?
    }

    data class Queue(val songs: List<Song>, val playing: Song?)

    private val _link = MutableStateFlow<String?>(null)
    /** Where guests join the playlist, once it is there. */
    val link: StateFlow<String?> = _link.asStateFlow()

    private val _missing = MutableSharedFlow<String>(extraBufferCapacity = 20)
    /** The names of guests' songs that can't be played here, as they turn up. */
    val missing: SharedFlow<String> = _missing.asSharedFlow()
    private val _isRead = MutableStateFlow(true)
    /** Whether guests' songs come through; not once Spotify failed to give the playlist [TRIES] times in a row. */
    val isRead: StateFlow<Boolean> = _isRead.asStateFlow()
    private var unread = 0
    /** How often a guest's song couldn't be looked for, by its id in Spotify. */
    private val failures = HashMap<String, Int>()

    /** Songs in the playlist, by their id in Music and by Spotify's. */
    private val songs = HashSet<String>()
    private val tracks = HashSet<String>()
    /** Songs on their way into the playlist. */
    private val waiting = LinkedHashMap<String, Song>()
    private var opening: Job? = null

    /** Collects the night's songs from the start; the playlist itself is made once somebody is there ([open]). */
    fun start(scope: CoroutineScope) {
        scope.launch {
            var before: Set<String>? = null
            queue.collect { now ->
                // One new song was picked by somebody. More at once are an album or a station: of those, what plays counts.
                val new = before?.let { old -> now.songs.filter { it.videoId !in old } }.orEmpty()
                before = now.songs.mapTo(HashSet()) { it.videoId }
                (listOfNotNull(new.singleOrNull(), now.playing)).forEach { if (it.videoId !in songs) waiting.putIfAbsent(it.videoId, it) }
            }
        }
    }

    /** Makes the playlist when a guest arrives, and keeps it and the queue the same from then on. */
    fun open(scope: CoroutineScope) {
        if (opening != null) return
        opening = scope.launch {
            val playlist = try {
                spotify.create().also { _link.value = spotify.invitation(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "The party has no shared playlist", e)
                return@launch
            }
            while (true) {
                exchange(playlist)
                delay(EVERY_MS)
            }
        }
    }

    /** One song that fails keeps none of the others back: it is tried again the next time. */
    private suspend fun exchange(playlist: String) {
        for (song in waiting.values.toList()) attempt("${song.title} didn't go into the shared playlist") {
            val track = spotify.find(song)
            if (track != null && track !in tracks) spotify.add(playlist, track)
            track?.let(tracks::add)
            songs += song.videoId
            waiting -= song.videoId
        }
        val there = attempt("The shared playlist wasn't read") { spotify.tracks(playlist) }
        unread = if (there == null) unread + 1 else 0
        _isRead.value = unread < TRIES
        for (shared in there.orEmpty()) {
            val track = shared.track
            if (track.id in tracks) continue
            val answer = attempt("${track.title} wasn't looked for") { Result.success(spotify.match(shared)) }
            if (answer == null && failures.merge(track.id, 1, Int::plus)!! < TRIES) continue
            val song = answer?.getOrNull()
            if (song != null) {
                songs += song.videoId // Before the queue has it, or it would come back here.
                if (!addToQueue(song, shared.addedBy.orEmpty())) { songs -= song.videoId; continue }
            } else {
                Log.w(TAG, "No song here for ${track.title} by ${track.artist}")
                _missing.emit(track.title)
            }
            tracks += track.id
        }
    }

    private suspend fun <T : Any> attempt(problem: String, work: suspend () -> T): T? = try { work() } catch (e: CancellationException) { throw e } catch (e: Exception) {
        Log.w(TAG, problem, e)
        null
    }

    private companion object {
        const val TAG = "MusicParty"
        const val EVERY_MS = 10_000L
        const val TRIES = 3
    }
}
