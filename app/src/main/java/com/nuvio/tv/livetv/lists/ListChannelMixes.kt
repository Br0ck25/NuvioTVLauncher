package com.nuvio.tv.livetv.lists

import android.content.Context
import com.nuvio.tv.core.discover.discoverLimit
import com.nuvio.tv.core.discover.fittingLimit
import com.nuvio.tv.core.ratinglimit.ratingLimitGateOrNull
import com.nuvio.tv.data.local.DiscoverMixStore
import com.nuvio.tv.domain.model.DiscoverMix
import com.nuvio.tv.domain.model.DiscoverMixes
import com.nuvio.tv.domain.model.Video
import kotlin.random.Random
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf

/** A show whose episodes come in a random order, as on its channel in Discover; [only] these when it keeps to a choice. */
internal data class RandomEpisodes(val unwatchedOnly: Boolean, val only: Set<Pair<Int, Int>>?)

/** The channels made in Discover that are switched on for Live TV, as channels [ListChannels] can schedule. */
internal object ListChannelMixes {
    private const val NUMBERS_AFTER = 500

    /** Where they are numbered from: after the channels made from lists, so those keep their numbers. */
    const val NUMBER_BASE = LIST_CHANNEL_NUMBER_BASE + NUMBERS_AFTER

    /** The profile's channels that are in Live TV, with only the shows its age limit lets through. */
    fun observe(context: Context, store: DiscoverMixStore, profileId: Int): Flow<List<DiscoverMix>> =
        if (!DiscoverMixes.available) flowOf(emptyList())
        else combine(store.observe(profileId), ratingLimitGateOrNull(context)?.limits ?: flowOf(emptyMap())) { mixes, _ ->
            val limit = discoverLimit(context)
            mixes.filter { it.liveTv }.map { it.fittingLimit(limit) }.filter { it.shows.isNotEmpty() }
        }.distinctUntilChanged()

    /** The same on every device: id and order come from the channel itself. */
    fun channelOf(mix: DiscoverMix): ListChannel = ListChannel(
        id = "mix-${mix.id}",
        name = mix.name,
        refs = listOf(ListRef.Mix(mix.id, sourceOf(mix), mix.name)),
        seed = mix.id.hashCode().toLong(),
    )

    private fun sourceOf(mix: DiscoverMix): String {
        val shows = mix.shows.map { "${it.type}:${it.id}" }.sorted()
        val only = mix.only.toSortedMap().map { (show, episodes) -> show + episodes.map { "${it.first}:${it.second}" }.sorted() }
        return "$shows$only${mix.unwatchedOnly}".hashCode().toString(16)
    }

    fun itemsOf(mix: DiscoverMix): List<ListItem> = mix.shows.map { show ->
        val only = if (mix.only.isEmpty()) null else mix.only[show.id].orEmpty()
        ListItem(show.id, show.type, show.name, show.poster, null, RandomEpisodes(mix.unwatchedOnly, only))
    }

    /**
     * The next of a show's [episodes]. Not one the channel has [played] (oldest first) while there are others; once all
     * have been on, any but the half that was on last, so nothing comes back soon.
     */
    fun pick(episodes: List<Video>, played: Set<String>, watched: Set<Pair<Int, Int>>, unwatchedOnly: Boolean, random: Random): Video? {
        val unplayed = episodes.filter { it.id !in played }
        val unseen = if (unwatchedOnly) unplayed.filter { (it.season to it.episode) !in watched } else unplayed
        unseen.ifEmpty { unplayed }.randomOrNull(random)?.let { return it }
        val ids = episodes.mapTo(HashSet()) { it.id }
        val lately = played.filter { it in ids }.takeLast(episodes.size / 2).toSet()
        return episodes.filter { it.id !in lately }.randomOrNull(random)
    }
}
