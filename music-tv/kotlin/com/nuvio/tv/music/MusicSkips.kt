package com.nuvio.tv.music

import com.music.bitchord.data.model.Song
import com.nuvio.tv.livetv.ui.PlainErrorKind
import com.nuvio.tv.livetv.ui.plainErrorKind
import com.nuvio.tv.youtube.mediaHttpStatus

/** The songs in a row that the player left out because they couldn't be played. Anything picked by hand starts it anew. */
internal class MusicSkips {
    private var failures = 0
    private var notThere = 0
    private val names = ArrayList<String>()

    /** The first one that failed, and where it was. */
    var first: Pair<Song, Long>? = null
        private set

    fun reset() {
        failures = 0
        notThere = 0
        first = null
        names.clear()
    }

    /** [song] stopped or never started, at [positionMs]. How many that makes: one that has played for a while starts it anew. */
    fun failed(song: Song, positionMs: Long): Int {
        if (positionMs >= PLAYED_MS) reset()
        if (first == null) first = song to positionMs
        names += song.title
        return ++failures
    }

    /** YouTube Music doesn't have Spotify's [song]. How many that makes. */
    fun missing(song: Song): Int {
        names += song.title
        return ++notThere
    }

    /** YouTube Music has the song now on. */
    fun found() { notThere = 0 }

    /** The last few left out, to tell about once; null when there are none. */
    fun takeNames(): String? {
        val shown = names.takeLast(NAMED).joinToString().ifEmpty { null }
        names.clear()
        return shown
    }

    companion object {
        /** After so many songs in a row that couldn't be played, play stops. */
        const val FAILED_TRIES = 5
        /** More when YouTube Music answered that it doesn't have a Spotify song: the connection works, and one album can have many. */
        const val NOT_FOUND_TRIES = 20
        /** How long Now Playing names them. */
        const val SKIPPED_SHOWN_MS = 6_000L

        private const val PLAYED_MS = 10_000L
        private const val NAMED = 3

        /** Nothing came back at all, which says nothing about the song. */
        fun isConnection(error: Throwable): Boolean = error is SearchFailed || error.mediaHttpStatus() == null &&
            plainErrorKind(error) in setOf(PlainErrorKind.OFFLINE, PlainErrorKind.TIMEOUT, PlainErrorKind.REFUSED)
    }
}
