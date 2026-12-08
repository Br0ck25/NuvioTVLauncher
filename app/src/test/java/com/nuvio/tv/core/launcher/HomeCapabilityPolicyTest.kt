package com.nuvio.tv.core.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeCapabilityPolicyTest {
    @Test
    fun `native home wins over accessibility regardless of binding state`() {
        for (enabled in listOf(false, true)) for (operational in listOf(false, true)) {
            assertEquals(HomeMechanism.NATIVE, HomeCapabilityPolicy.mechanism(true, enabled, operational))
        }
    }

    @Test
    fun `fallback requires both authorization and live binding`() {
        assertEquals(HomeMechanism.ACCESSIBILITY, HomeCapabilityPolicy.mechanism(false, true, true))
        assertEquals(HomeMechanism.UNAVAILABLE, HomeCapabilityPolicy.mechanism(false, true, false))
        assertEquals(HomeMechanism.UNAVAILABLE, HomeCapabilityPolicy.mechanism(false, false, true))
        assertEquals(HomeMechanism.UNAVAILABLE, HomeCapabilityPolicy.mechanism(false, false, false))
    }
}
