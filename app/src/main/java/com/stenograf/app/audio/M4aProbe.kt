package com.stenograf.app.audio

import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.File
import java.nio.ByteBuffer

/** A non-empty MP4 container alone says nothing about the audio inside it. */
internal fun playableM4aDurationMs(file: File): Long? {
    val extractor = MediaExtractor()
    try {
        extractor.setDataSource(file.absolutePath)
        for (index in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(index)
            if (format.getString(MediaFormat.KEY_MIME)?.startsWith("audio/") != true) continue
            if (!format.containsKey(MediaFormat.KEY_DURATION)) continue
            val durationUs = format.getLong(MediaFormat.KEY_DURATION)
            if (durationUs <= 0L) continue
            extractor.selectTrack(index)
            val frame = ByteBuffer.allocate(64 * 1024)
            if (extractor.readSampleData(frame, 0) <= 0) return null
            return (durationUs / 1_000L).coerceAtLeast(1L)
        }
        return null
    } catch (_: Exception) {
        return null
    } finally {
        extractor.release()
    }
}
