package com.nuvio.tv.music

import com.music.bitchord.data.model.Song

/*
 * The songs somebody put in the queue themselves ([MusicPlayerStore.State.picked]) play right after the one on, in the order
 * they were picked. The rest of a station, an album or a playlist only follows them.
 */

/** The picked songs still to come. */
internal val MusicPlayerStore.State.picksWaiting: List<Song> get() = queue.drop(index + 1).filter { it.videoId in picked }

/** With [song] behind the one on and the picked songs there, or before those too when [first]; also when it waits further on already. */
internal fun MusicPlayerStore.State.withPick(song: Song, first: Boolean): MusicPlayerStore.State {
    val on = index - queue.take(index).count { it.videoId == song.videoId }
    val rest = queue.filter { it.videoId != song.videoId }
    val at = on + 1 + if (first) 0 else rest.drop(on + 1).takeWhile { it.videoId in picked }.size
    return copy(queue = rest.take(at) + song + rest.drop(at), index = on, picked = picked + song.videoId)
}

/** The order without shuffle, with [song] behind the same one as in [queue]. */
internal fun List<Song>.withPickAsIn(queue: List<Song>, song: Song): List<Song> = filter { it.videoId != song.videoId }.let { all ->
    val before = queue[queue.indexOfFirst { it.videoId == song.videoId } - 1].videoId
    val to = all.indexOfFirst { it.videoId == before } + 1
    all.take(to) + song + all.drop(to)
}
