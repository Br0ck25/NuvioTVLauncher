package com.nuvio.tv.ui.screens.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AudioDelaySoundTest {
    @Test fun `what the output is given says which delay counts`() {
        listOf("audio/ac3", "audio/eac3", "audio/eac3-joc", "audio/ac4").forEach { assertEquals(it, AudioDelaySound.DOLBY_DIGITAL, AudioDelaySound.ofMime(it)) }
        listOf("audio/true-hd", "audio/vnd.dts", "audio/vnd.dts.hd", "audio/vnd.dts.hd;profile=lbr").forEach { assertEquals(it, AudioDelaySound.LOSSLESS, AudioDelaySound.ofMime(it)) }
        listOf("audio/raw", "audio/mp4a-latm").forEach { assertEquals(it, AudioDelaySound.DECODED, AudioDelaySound.ofMime(it)) }
        assertNull(AudioDelaySound.ofMime(null))
    }

    @Test fun `mpv names it after its output`() {
        assertEquals(AudioDelaySound.DOLBY_DIGITAL, AudioDelaySound.ofMpv("spdif-eac3"))
        assertEquals(AudioDelaySound.DOLBY_DIGITAL, AudioDelaySound.ofMpv("spdif-ac3"))
        assertEquals(AudioDelaySound.LOSSLESS, AudioDelaySound.ofMpv("spdif-dts-hd"))
        assertEquals(AudioDelaySound.LOSSLESS, AudioDelaySound.ofMpv("spdif-truehd"))
        assertEquals(AudioDelaySound.DECODED, AudioDelaySound.ofMpv("floatp"))
        assertNull(AudioDelaySound.ofMpv(""))
        assertNull(AudioDelaySound.ofMpv(null))
    }
}
