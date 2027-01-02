package com.nuvio.tv.ui.screens.player

import android.util.Log
import androidx.annotation.StringRes
import androidx.media3.common.MimeTypes
import com.nuvio.tv.R
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * What kind of sound goes out to the TV or receiver. A receiver takes its own time for each, so the delay remembered for a
 * device is kept for each of them. From NuvioPLaucher d790c45b7 (Nuvio Arc).
 */
enum class AudioDelaySound(val key: String, @StringRes val label: Int) {
    DECODED("pcm", R.string.audio_delay_for_decoded),
    /** Dolby Digital and Dolby Digital Plus, with Atmos or not. */
    DOLBY_DIGITAL("dolby_digital", R.string.audio_delay_for_dolby_digital),
    /** TrueHD and every DTS. */
    LOSSLESS("hd", R.string.audio_delay_for_lossless);

    companion object {
        /** What the sound output was given: a film's own sound passed on as it is, or already decoded. */
        fun ofMime(mime: String?): AudioDelaySound? = when {
            mime == null -> null
            mime in DOLBY_DIGITAL_MIMES -> DOLBY_DIGITAL
            mime == MimeTypes.AUDIO_TRUEHD || mime.startsWith(MimeTypes.AUDIO_DTS) -> LOSSLESS
            else -> DECODED
        }

        /** mpv's name for its output: "spdif-eac3" when the sound is passed on, "s16" or "float" when it is decoded. */
        fun ofMpv(format: String?): AudioDelaySound? = when {
            format.isNullOrBlank() -> null
            !format.startsWith("spdif", ignoreCase = true) -> DECODED
            format.contains("ac3", ignoreCase = true) -> DOLBY_DIGITAL
            else -> LOSSLESS
        }

        private val DOLBY_DIGITAL_MIMES = setOf(MimeTypes.AUDIO_AC3, MimeTypes.AUDIO_E_AC3, MimeTypes.AUDIO_E_AC3_JOC, MimeTypes.AUDIO_AC4)
    }
}

/** The delay saved for [sound] on [routeKey]; without one, the one saved before there was one for each kind. */
internal suspend fun PlayerRuntimeController.savedAudioDelayMs(routeKey: String, sound: AudioDelaySound?): Int =
    sound?.let { audioDelayRouteDataStore.loadDelayMs("$routeKey|${it.key}") } ?: audioDelayRouteDataStore.loadDelayMs(routeKey) ?: 0

/** The kind of sound going out now, or null while nothing plays yet. Bluetooth only carries decoded sound. */
internal fun PlayerRuntimeController.currentAudioDelaySound(isBluetooth: Boolean): AudioDelaySound? = when {
    isBluetooth -> AudioDelaySound.DECODED
    isUsingMpvEngine() -> AudioDelaySound.ofMpv(mpvView?.getAudioOutputFormat())
    else -> AudioDelaySound.ofMime(playbackSpeedAwareAudioSink?.activeInputFormat?.sampleMimeType)
}

/** A new sound output for the player: [onAudioOutputSoundChanged] hears from it what it is given. */
internal fun PlayerRuntimeController.useAudioSink(sink: PlaybackSpeedAwareAudioSink) {
    playbackSpeedAwareAudioSink = sink
    sink.onConfigured = { scope.launch { if (playbackSpeedAwareAudioSink === sink) onAudioOutputSoundChanged() } }
}

/** The sound going out may be of another kind now (another track, decoded or not): its own delay then. */
internal suspend fun PlayerRuntimeController.onAudioOutputSoundChanged() {
    if (!rememberAudioDelayPerDeviceEnabled || isReleasingPlayer) return
    val route = currentAudioOutputRoute ?: return
    val sound = currentAudioDelaySound(route.isBluetooth) ?: return
    if (sound == _uiState.value.audioDelaySound) return
    val savedMs = savedAudioDelayMs(route.key, sound)
    if (currentAudioOutputRoute?.key != route.key || currentAudioDelaySound(route.isBluetooth) != sound) return
    _uiState.update { it.copy(audioDelaySound = sound) }
    audioDelayParts = audioDelayParts.withDevice(savedMs)
    applyEffectiveAudioDelay()
    Log.d(PlayerRuntimeController.TAG, "Applied audio delay ${savedMs}ms for route=${route.key} sound=${sound.key}")
}
