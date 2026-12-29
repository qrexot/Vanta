package com.stenograf.app.audio

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.SystemClock
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Hardware/OS AAC LC + MP4/M4A writer for compact multi-hour 48 kHz recordings.
 */
class M4aAudioWriter(
    private val outputFile: File,
    private val sampleRate: Int = 48_000,
    private val bitRate: Int = 128_000
) {
    private val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, 1).apply {
        setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
        setInteger(MediaFormat.KEY_BIT_RATE, bitRate)
        setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16 * 1024)
    }

    private val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
    private val muxer: MediaMuxer
    private var wroteFrame = false
    private var trackIndex = -1
    private var muxerStarted = false
    private var samplesEncoded: Long = 0L
    private var closed = false

    init {
        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()
            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        } catch (failure: Exception) {
            runCatching { codec.release() }
            throw failure
        }
    }

    fun writePcm16(samples: ShortArray, count: Int) {
        if (closed || count <= 0) return
        var offset = 0
        val deadline = SystemClock.elapsedRealtime() + 750L
        while (offset < count) {
            check(SystemClock.elapsedRealtime() < deadline) { "AAC encoder stopped accepting audio" }
            val inIdx = codec.dequeueInputBuffer(10_000L)
            if (inIdx >= 0) {
                val inputBuf = checkNotNull(codec.getInputBuffer(inIdx))
                inputBuf.clear()
                val maxShorts = inputBuf.remaining() / 2
                val toWrite = minOf(maxShorts, count - offset)
                check(toWrite > 0) { "Empty AAC input buffer" }
                inputBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(samples, offset, toWrite)
                val ptsUs = (samplesEncoded * 1_000_000L) / sampleRate
                codec.queueInputBuffer(inIdx, 0, toWrite * 2, ptsUs, 0)
                samplesEncoded += toWrite
                offset += toWrite
            }
            drain(endOfStream = false)
        }
    }

    fun close() {
        if (closed) return
        closed = true
        try {
            // Backpressure can temporarily hide the input buffer used for the EOS marker.
            // Drain pending frames before retrying instead of silently dropping the tail.
            val deadline = SystemClock.elapsedRealtime() + 1_500L
            while (true) {
                check(SystemClock.elapsedRealtime() < deadline) { "AAC input did not finish" }
                val index = codec.dequeueInputBuffer(10_000L)
                if (index >= 0) {
                    val ptsUs = samplesEncoded * 1_000_000L / sampleRate
                    codec.queueInputBuffer(index, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    break
                }
                drain(endOfStream = false)
            }
            drain(endOfStream = true)
            check(samplesEncoded == 0L || wroteFrame) { "AAC produced no frames" }
        } finally {
            runCatching { codec.stop() }
            runCatching { codec.release() }
            try {
                if (muxerStarted) muxer.stop()
            } finally {
                runCatching { muxer.release() }
            }
        }
    }

    private fun drain(endOfStream: Boolean) {
        val info = MediaCodec.BufferInfo()
        val deadline = SystemClock.elapsedRealtime() + if (endOfStream) 1_500L else 750L
        while (SystemClock.elapsedRealtime() < deadline) {
            val index = codec.dequeueOutputBuffer(info, if (endOfStream) 10_000L else 0L)
            when {
                index == MediaCodec.INFO_TRY_AGAIN_LATER -> if (!endOfStream) return
                index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    check(!muxerStarted) { "AAC stream changed format" }
                    trackIndex = muxer.addTrack(codec.outputFormat)
                    muxer.start()
                    muxerStarted = true
                }
                index >= 0 -> {
                    try {
                        if (info.size > 0 && (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                            check(muxerStarted) { "AAC format missing" }
                            val frame = checkNotNull(codec.getOutputBuffer(index))
                            frame.position(info.offset)
                            frame.limit(info.offset + info.size)
                            muxer.writeSampleData(trackIndex, frame, info)
                            wroteFrame = true
                        }
                    } finally {
                        codec.releaseOutputBuffer(index, false)
                    }
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) return
                }
            }
        }
        check(!endOfStream) { "AAC output did not finish" }
    }
}
