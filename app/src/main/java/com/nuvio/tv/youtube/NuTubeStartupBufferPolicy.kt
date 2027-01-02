package com.nuvio.tv.youtube

/** Avoids making nuTube VOD playback wait on the general-purpose player's larger startup buffer. */
internal object NuTubeStartupBufferPolicy {
    const val MAX_INITIAL_BUFFER_MS = 1_000

    fun initialBufferMs(configuredMs: Int): Int =
        configuredMs.coerceAtLeast(1).coerceAtMost(MAX_INITIAL_BUFFER_MS)

    /** How much is loaded before the first picture moves: less for a [nuTube] video than for a film. */
    fun startMs(nuTube: Boolean, configuredMs: Int): Int = if (nuTube) initialBufferMs(configuredMs) else configuredMs
}
