package com.nuvio.tv.data.mediaserver

import com.nuvio.tv.core.player.LowQualityGroups
import com.nuvio.tv.core.player.SourceHealth
import com.nuvio.tv.core.player.StreamQualityRank
import com.nuvio.tv.data.local.BadStreamLinks
import com.nuvio.tv.data.local.PlayerSettings
import com.nuvio.tv.data.local.StreamAutoPlayMode
import com.nuvio.tv.domain.model.AddonStreams
import com.nuvio.tv.domain.model.DebridStreamPreferences
import com.nuvio.tv.domain.model.Stream
import com.nuvio.tv.livetv.ondemand.OnDemandFirst

/**
 * A media server moved to the very top of the Add-ons list: Play starts its copy of a title, with Best quality too, and
 * picks among the other sources as usual when it has none. Text match keeps to its text.
 */
object ServerFirst {
    /** The connection at the top, kept up to date by [ServerRepository]. */
    @Volatile
    var id: String? = null

    internal fun follow(connections: List<ServerConnection>) {
        id = connections.firstOrNull { it.enabled && it.addonsAbove?.isEmpty() == true }?.id
    }

    fun pick(streams: List<Stream>, mode: StreamAutoPlayMode, rules: DebridStreamPreferences?, lowQuality: LowQualityGroups): Stream? {
        val top = id ?: return null
        if (mode != StreamAutoPlayMode.FIRST_STREAM && mode != StreamAutoPlayMode.QUALITY_RANK) return null
        val copies = streams.filter { it.serverTarget?.item?.connectionId == top && !BadStreamLinks.isBad(it) && !SourceHealth.isResting(it) }
        return if (mode == StreamAutoPlayMode.QUALITY_RANK) StreamQualityRank.rank(copies, rules, lowQuality).firstOrNull() else copies.firstOrNull()
    }

    /** Auto-play gives the server at the top this moment to answer before it takes another source. */
    fun isAwaited(groups: List<AddonStreams>, waitedMs: Long, mode: StreamAutoPlayMode): Boolean {
        val top = id ?: return false
        return waitedMs < OnDemandFirst.LOOK_UP_MS && mode != StreamAutoPlayMode.REGEX_MATCH &&
            groups.none { group -> group.streams.any { it.serverTarget?.item?.connectionId == top } }
    }
}

/** What goes before every rule of auto-play: the provider's copy ([OnDemandFirst]), then the server at the top ([ServerFirst]). */
object PlayFirst {
    fun pick(streams: List<Stream>, mode: StreamAutoPlayMode, rules: DebridStreamPreferences?, lowQuality: LowQualityGroups): Stream? =
        OnDemandFirst.pick(streams, mode, rules, lowQuality) ?: ServerFirst.pick(streams, mode, rules, lowQuality)

    fun pick(found: List<AddonStreams>, settings: PlayerSettings): Stream? =
        pick(found.flatMap { it.streams }, settings.streamAutoPlayMode, settings.streamQualityRules, settings.streamLowQualityGroups)
}
