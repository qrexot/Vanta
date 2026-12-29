package com.stenograf.app.service

/** Only transitions can publish a notification. SystemUI owns all the clock ticks. */
internal enum class RecordingNotice {
    STARTING, RUNNING, WAITING, PAUSED, SAVING;

    val hasTransport get() = this != STARTING && this != SAVING
    fun startTime(nowMs: Long, capturedMs: Long): Long? =
        if (this == RUNNING) nowMs - capturedMs.coerceIn(0L, nowMs) else null

    companion object {
        fun resolve(finishing: Boolean, paused: Boolean, waiting: Boolean, hasAudio: Boolean) = when {
            finishing -> SAVING
            paused -> PAUSED
            waiting -> WAITING
            hasAudio -> RUNNING
            else -> STARTING
        }
    }
}
