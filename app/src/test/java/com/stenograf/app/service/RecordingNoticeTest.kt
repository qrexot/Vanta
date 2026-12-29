package com.stenograf.app.service

import org.junit.Assert.*
import org.junit.Test

class RecordingNoticeTest {
    @Test fun preparationAndSavingAreStatic() {
        assertEquals(RecordingNotice.STARTING, RecordingNotice.resolve(false, false, false, false))
        for (mode in RecordingNotice.entries) {
            assertEquals(mode == RecordingNotice.RUNNING, mode.startTime(40_000, 18_541) != null)
            assertEquals(mode !in listOf(RecordingNotice.STARTING, RecordingNotice.SAVING), mode.hasTransport)
        }
    }

    @Test fun sameStateDoesNotRequireClockNotifications() {
        var previous = RecordingNotice.STARTING
        var updates = 0
        repeat(7201) {
            val mode = RecordingNotice.resolve(false, false, false, true)
            if (previous != mode) updates++
            previous = mode
        }
        assertEquals(1, updates)
    }

    @Test fun rapidPausesAndLongInterruptionExcludeLostTime() {
        var wall = 1_800_000_000_000L
        var samplesMs = 3_599_980L
        repeat(20) {
            val paused = RecordingNotice.resolve(false, true, false, true)
            assertNull(paused.startTime(wall, samplesMs))
            wall += if (it == 5) 300_000L else 60L
            val waiting = RecordingNotice.resolve(false, false, true, true)
            assertNull(waiting.startTime(wall, samplesMs))
            wall += 40
            samplesMs += 40
            val running = RecordingNotice.resolve(false, false, false, true)
            assertEquals(samplesMs, wall - requireNotNull(running.startTime(wall, samplesMs)))
        }
        assertEquals(3_600_780L, samplesMs)
    }

    @Test fun stopAndPauseOverrideLateFrames() {
        assertEquals(RecordingNotice.WAITING, RecordingNotice.resolve(false, false, true, false))
        assertEquals(RecordingNotice.PAUSED, RecordingNotice.resolve(false, true, true, true))
        assertEquals(RecordingNotice.SAVING, RecordingNotice.resolve(true, true, true, true))
        assertEquals(RecordingNotice.SAVING, RecordingNotice.resolve(true, false, false, false))
    }
}
