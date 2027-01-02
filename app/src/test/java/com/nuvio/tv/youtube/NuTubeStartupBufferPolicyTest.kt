package com.nuvio.tv.youtube

import org.junit.Assert.assertEquals
import org.junit.Test

class NuTubeStartupBufferPolicyTest {
    @Test fun `caps only values above the normal player startup threshold`() {
        assertEquals(1_000, NuTubeStartupBufferPolicy.initialBufferMs(5_000))
        assertEquals(800, NuTubeStartupBufferPolicy.initialBufferMs(800))
    }

    @Test fun `only nuTube starts on less`() {
        assertEquals(1_000, NuTubeStartupBufferPolicy.startMs(nuTube = true, 1_500))
        assertEquals(1_500, NuTubeStartupBufferPolicy.startMs(nuTube = false, 1_500))
    }

    @Test fun `keeps configured values in a safe positive range`() {
        assertEquals(1, NuTubeStartupBufferPolicy.initialBufferMs(0))
        assertEquals(1, NuTubeStartupBufferPolicy.initialBufferMs(-10))
    }
}
