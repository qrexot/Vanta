package com.stenograf.app.service

/** Non-blocking reads frequently return zero between frames. Only a sustained stall is a failure. */
internal class MicrophoneWatchdog(startMs: Long) {
    private var lastDataMs = startMs
    private var readErrors = 0
    private var attempts = 0

    fun shouldReopen(read: Int, nowMs: Long, disconnected: Boolean): Boolean {
        if (read > 0) {
            lastDataMs = nowMs
            readErrors = 0
            attempts = 0
            return false
        }
        if (read < 0) readErrors++
        return disconnected || readErrors >= 3 || nowMs - lastDataMs >= 2_000L
    }

    fun onOpened(nowMs: Long) {
        lastDataMs = nowMs
        readErrors = 0
    }

    fun retryDelayMs(): Long = 100L shl (attempts++).coerceAtMost(4)
}
