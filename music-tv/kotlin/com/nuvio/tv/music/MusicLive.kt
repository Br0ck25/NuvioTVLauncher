package com.nuvio.tv.music

import com.music.bitchord.data.model.Song

/** Tells live recordings from studio ones by how catalogs name them, so that one only plays when it was asked for. */
internal object MusicLive {
    /** "Song (Live at Wembley)", "Song - Live", or a plain title on "Raffi in Concert"; not "Live and Let Die" or "Live Forever". */
    fun isLive(title: String, album: String? = null): Boolean =
        ANYWHERE.containsMatchIn(title) || asides(title).any(::saysLive) ||
            !album.isNullOrBlank() && (ANYWHERE.containsMatchIn(album) || saysLive(album.trim()) || asides(album).any(::saysLive))

    fun isLive(song: Song) = isLive(song.title, song.albumName)

    /** [songs] without the live ones, or all of them when there is nothing else. [keep]: this video stays. */
    fun studio(songs: List<Song>, keep: String? = null): List<Song> {
        val studio = songs.filter { it.videoId == keep || !isLive(it) }
        return if (studio.all { it.videoId == keep }) songs else studio
    }

    /** What a search for [words] found, the live versions after the others unless live is what was asked for. */
    fun last(songs: List<Song>, words: String): List<Song> = if (ASKED.containsMatchIn(words)) songs else songs.sortedBy { isLive(it) }

    /** What stands in brackets or after a dash. */
    private fun asides(title: String): List<String> =
        BRACKETS.findAll(title).map { it.groupValues[1].trim() }.toList() + title.replace(BRACKETS, " ").split(DASH).drop(1).map { it.trim() }

    private fun saysLive(aside: String) = STARTS.containsMatchIn(aside) || ENDS.containsMatchIn(aside)

    /** Words before "live" that make it something one does. */
    private const val VERB = "(?<!\\b(?:to|we|i|you|they|us|me|who|how|where|could|can|can't|will|must|gotta|wanna|long|let|and|never|only)\\s)"
    private const val TAKE = "version|versions|recording|recordings|sessions?|video|performance|audio|mix|edit|take|lounge|tour|concert|bootleg|acoustic"
    private val BRACKETS = Regex("[(\\[]([^)\\]]*)[)\\]]")
    private val DASH = Regex("\\s+[-–—|]\\s*|\\s*[|:]\\s+")
    private val STARTS = Regex("^live(?:$|\\s*[!/,;@]|\\s+(?:at|from|@|\\d|(?:on|in)\\s+(?!the moment\\b|me\\b|you\\b|it\\b|my\\b|your\\b)\\S+|$TAKE)\\b)", RegexOption.IGNORE_CASE)
    private val ENDS = Regex("$VERB\\blive(?:\\s+(?:$TAKE))*(?:\\s+\\d{4})?$", RegexOption.IGNORE_CASE)
    private val ANYWHERE = Regex(
        "\\S\\s+$VERB\\blive\\s+(?:at|from|in concert)\\b|\\brecorded live\\b|\\bin concert\\b|\\bunplugged\\b|\\b(?:ao vivo|en vivo|en directo|dal vivo|en concierto)\\b|ライブ|라이브|现场|現場",
        RegexOption.IGNORE_CASE
    )
    private val ASKED = Regex("\\b(?:live|concert|unplugged|ao vivo|en vivo|en directo|dal vivo)\\b|ライブ|라이브|现场|現場", RegexOption.IGNORE_CASE)
}
