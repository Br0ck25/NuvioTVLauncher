package com.nuvio.tv.youtube

import android.content.Context
import android.util.Log
import com.liskovsoft.mediaserviceinterfaces.data.MediaItem

/**
 * One line for each channel in [page] and [listed], by name, with the id either has for it. One without an id (YouTube often
 * gives none) goes by its name: a video is also known by its channel's name (AlertSettings.wantsChannel).
 */
internal fun channelsWithIds(page: List<Pair<String?, String>>, listed: List<Pair<String?, String>>): List<Pair<String, String>> {
    val ids = page.mapNotNull { (id, name) -> id?.let { name.trim().lowercase() to it } }.toMap()
    return (page + listed).map { (id, name) -> name.trim().let { n -> (id?.takeIf(String::isNotBlank) ?: ids[n.lowercase()] ?: "name:${n.lowercase()}") to n } }
        .filter { it.second.isNotBlank() }.distinctBy { it.first }.sortedBy { it.second.lowercase() }
}

/** [list] with the [picked] ones it lacks, and the ids in it that are picked. One picked by name stays picked once its id is known. */
internal fun channelsToPick(list: List<Pair<String, String>>, picked: Map<String, String>): Pair<List<Pair<String, String>>, List<String>> {
    val names = list.mapTo(HashSet()) { it.second.lowercase() }
    val all = (list + picked.toList().filter { it.second.lowercase() !in names }).distinctBy { it.first }
    val pickedNames = picked.values.mapTo(HashSet()) { it.lowercase() }
    return all to all.filter { it.first in picked || it.second.lowercase() in pickedNames }.map { it.first }
}

/** A heading in YouTube's list of channels ("A-Z"), not a channel: it has neither an id nor a picture. */
internal fun MediaItem.isListHeading(): Boolean = channelId.isNullOrBlank() && cardImageUrl.isNullOrBlank()

/** What phone notifications (alerts/) read from nuTube. Blocking (network): call off the main thread. */
object NuTubeAlertFeed {
    data class Video(val id: String, val title: String, val channelId: String?, val channel: String?)

    private fun signedIn(context: Context) =
        YouTubeAccountScopes.engine(context, AccountScope.NUTUBE).takeIf { it.signInService.isSigned }

    /** The newest videos of the channels subscribed to, newest first; null when signed out or YouTube didn't answer. */
    fun newest(context: Context): List<Video>? = runCatching {
        val engine = signedIn(context) ?: return null
        val list = engine.contentService.subscriptionsObserve.blockingFirst()?.mediaItems ?: return null
        val hidden = YouTubeSettings.hiddenChannels(context).mapTo(HashSet()) { it.first }
        val words = YouTubeSettings.hiddenKeywords(context).map { it.lowercase() }
        list.mapNotNull { i -> video(i)?.takeIf { it.channelId !in hidden && words.none { w -> w in "${it.title} ${it.channel}".lowercase() } } }
            .distinctBy { it.id }
    }.onFailure { Log.w("NuTubeAlertFeed", "no subscriptions", it) }.getOrNull()

    private fun video(i: MediaItem): Video? {
        val id = i.videoId ?: return null
        if (i.type == MediaItem.TYPE_CHANNEL || i.type == MediaItem.TYPE_PLAYLIST || i.isShorts || i.isUpcoming) return null
        return Video(id, i.title.orEmpty(), i.channelId, i.author?.substringBefore(" • "))
    }

    /** No account on nuTube. The engine alone can't tell: it says "not signed in" for a moment after the app starts, and once a token ran out. */
    fun signedOut(context: Context): Boolean = runCatching { YouTubeAccountScopes.accounts(context, AccountScope.NUTUBE).isEmpty() }.getOrDefault(false)

    /**
     * The channels subscribed to, id to name, by name; null when signed out or YouTube didn't answer. YouTube's own page may have
     * the ids; the engine's list has every channel, mostly without its id, so those take the page's by name.
     */
    fun channels(context: Context): List<Pair<String, String>>? = runCatching {
        if (signedOut(context)) return null
        if (signedIn(context) == null && !YouTubeAccountScopes.recover(context, AccountScope.NUTUBE)) return null
        val page = runCatching { SubscriptionsPage.load() }.onFailure { Log.w("NuTubeAlertFeed", "no subscriptions page", it) }.getOrNull()
        val listed = runCatching { YouTubeAccountScopes.engine(context, AccountScope.NUTUBE).contentService.subscribedChannelsByNameObserve.blockingFirst() }
            .onFailure { Log.w("NuTubeAlertFeed", "no list of channels", it) }.getOrNull()?.mediaItems
        if (page == null && listed == null) return null
        channelsWithIds(
            page?.let { it.allChannels + it.topChannels }.orEmpty().map { it.channelId to it.item.title.orEmpty() },
            listed.orEmpty().filterNotNull().filterNot { it.isListHeading() }.map { it.channelId to it.title.orEmpty() }
        )
    }.onFailure { Log.w("NuTubeAlertFeed", "no channels", it) }.getOrNull()
}
