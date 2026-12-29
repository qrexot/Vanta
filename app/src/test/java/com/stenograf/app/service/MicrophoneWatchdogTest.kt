package com.stenograf.app.service

import org.junit.Assert.*
import org.junit.Test

class MicrophoneWatchdogTest {
    @Test fun emptyReadsBetweenFramesDoNotTriggerReopen() {
        val mic = MicrophoneWatchdog(0L)
        repeat(200) { n ->
            assertFalse(mic.shouldReopen(if (n % 3 == 0) 640 else 0, n * 20L, false))
        }
    }

    @Test fun prolongedStallAndDeadObjectTriggerRecovery() {
        val mic = MicrophoneWatchdog(500L)
        assertFalse(mic.shouldReopen(0, 2_499L, false))
        assertTrue(mic.shouldReopen(0, 2_500L, false))
        mic.onOpened(4_000L)
        assertFalse(mic.shouldReopen(0, 4_050L, false))
        assertTrue(mic.shouldReopen(-6, 4_100L, true))
    }

    @Test fun readFailuresAreBoundedAndRecoveryResetsBackoff() {
        val mic = MicrophoneWatchdog(0L)
        assertFalse(mic.shouldReopen(-1, 10, false))
        assertFalse(mic.shouldReopen(-1, 20, false))
        assertTrue(mic.shouldReopen(-1, 30, false))
        assertEquals(listOf(100L, 200L, 400L, 800L, 1_600L, 1_600L), List(6) { mic.retryDelayMs() })
        mic.onOpened(5_000L)
        assertFalse(mic.shouldReopen(120, 5_001L, false))
        assertEquals(100L, mic.retryDelayMs())
        assertFalse(mic.shouldReopen(-1, 5_002L, false))
    }
}
