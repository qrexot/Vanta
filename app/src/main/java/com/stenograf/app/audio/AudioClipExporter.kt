package com.stenograf.app.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import com.stenograf.app.export.TranscriptExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Cuts a millisecond-accurate audio quote from a recording and encodes it as
 * an MPEG-1 Layer III (`.mp3`, `audio/mpeg`) clip ready for instant inline playback
 * in Telegram, WhatsApp, and other messengers.
 */
object AudioClipExporter {

    private const val TARGET_SAMPLE_RATE = 44_100
    private const val TARGET_BIT_RATE_KBPS = 128
    private const val MIN_CLIP_MS = 300L
    private const val FADE_MS = 25
    private const val MAX_CACHED_CLIPS = 12

    suspend fun exportMp3Clip(
        context: Context,
        sourceAudioPath: String,
        startMs: Long,
        endMs: Long,
        title: String
    ): File = withContext(Dispatchers.IO) {
        val sourceFile = File(sourceAudioPath)
        require(sourceFile.isFile && sourceFile.length() > 0L) { "Audio file not found" }

        val safeStartMs = startMs.coerceAtLeast(0L)
        val safeEndMs = endMs.coerceAtLeast(safeStartMs + MIN_CLIP_MS)

        val clipsDir = File(context.cacheDir, "exports/clips").apply { mkdirs() }
        pruneOldClips(clipsDir)

        val base = TranscriptExporter.safeBaseName(title).take(40)
        val stamp = "${formatCompactStamp(safeStartMs)}-${formatCompactStamp(safeEndMs)}"
        val outFile = File(clipsDir, "${base}_clip_${stamp}.mp3")
        if (outFile.exists()) outFile.delete()

        renderMp3Clip(sourceFile, safeStartMs, safeEndMs, outFile)
        outFile
    }

    suspend fun exportMp3ClipToUri(
        context: Context,
        sourceAudioPath: String,
        startMs: Long,
        endMs: Long,
        title: String,
        destUri: Uri
    ) = withContext(Dispatchers.IO) {
        val tempFile = exportMp3Clip(context, sourceAudioPath, startMs, endMs, title)
        try {
            TranscriptExporter.copyAudioFileToUri(context, tempFile, destUri)
        } finally {
            tempFile.delete()
        }
    }

    fun suggestedClipFileName(title: String, startMs: Long, endMs: Long): String {
        val base = TranscriptExporter.safeBaseName(title).take(40)
        val stamp = "${formatCompactStamp(startMs.coerceAtLeast(0L))}-${formatCompactStamp(endMs.coerceAtLeast(startMs + MIN_CLIP_MS))}"
        return "${base}_clip_${stamp}.mp3"
    }

    private fun renderMp3Clip(
        sourceFile: File,
        startMs: Long,
        endMs: Long,
        outputFile: File
    ) {
        val mono48k = decodeExactRangeToMono(sourceFile, startMs, endMs)
        require(mono48k.isNotEmpty()) { "Selected audio range is empty" }

        applyEdgeFade(mono48k, TARGET_SAMPLE_RATE, FADE_MS)

        val encoded = NativeMp3Encoder.encodeMonoPcm16ToMp3(
            pcm = mono48k,
            sampleRate = TARGET_SAMPLE_RATE,
            bitrateKbps = TARGET_BIT_RATE_KBPS,
            outputPath = outputFile.absolutePath
        )
        require(encoded && outputFile.isFile && outputFile.length() > 0L) {
            "Failed to encode MP3 audio clip"
        }
    }

    private fun decodeExactRangeToMono(
        sourceFile: File,
        startMs: Long,
        endMs: Long
    ): ShortArray {
        val startUs = startMs * 1000L
        val endUs = endMs * 1000L
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(sourceFile.absolutePath)
            var audioTrackIndex = -1
            var inputFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    inputFormat = fmt
                    break
                }
            }
            require(audioTrackIndex >= 0 && inputFormat != null) { "No audio track found" }

            extractor.selectTrack(audioTrackIndex)
            val seekUs = (startUs - 500_000L).coerceAtLeast(0L)
            extractor.seekTo(seekUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)

            val mime = inputFormat.getString(MediaFormat.KEY_MIME)!!
            var sampleRate = inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channels = inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)

            codec = MediaCodec.createDecoderByType(mime).apply {
                configure(inputFormat, null, null, 0)
                start()
            }

            val outSamples = ShortChunkAccumulator()
            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var runningPtsUs = -1L

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)!!
                        val sampleSize = extractor.readSampleData(inBuf, 0)
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            val ptsUs = extractor.sampleTime
                            codec.queueInputBuffer(inIdx, 0, sampleSize, ptsUs, 0)
                            extractor.advance()
                            if (ptsUs > endUs + 500_000L) {
                                inputDone = true
                                val eosIdx = codec.dequeueInputBuffer(10_000L)
                                if (eosIdx >= 0) {
                                    codec.queueInputBuffer(eosIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                }
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val fmt = codec.outputFormat
                        if (fmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (fmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channels = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                        }
                    }
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && bufferInfo.size > 0) {
                            val frameBytes = 2 * channels
                            val totalFrames = bufferInfo.size / frameBytes
                            val bufStartUs = if (bufferInfo.presentationTimeUs >= 0L) {
                                if (runningPtsUs < 0L || abs(bufferInfo.presentationTimeUs - runningPtsUs) > 50_000L) {
                                    bufferInfo.presentationTimeUs
                                } else {
                                    runningPtsUs
                                }
                            } else {
                                runningPtsUs.coerceAtLeast(0L)
                            }
                            val frameDurationUs = 1_000_000.0 / sampleRate.toDouble()
                            val bufEndUs = bufStartUs + (totalFrames * frameDurationUs).toLong()
                            runningPtsUs = bufEndUs

                            if (bufEndUs > startUs && bufStartUs < endUs) {
                                val firstFrame = if (bufStartUs < startUs) {
                                    ((startUs - bufStartUs) / frameDurationUs).toInt().coerceIn(0, totalFrames)
                                } else 0
                                val lastFrame = if (bufEndUs > endUs) {
                                    ((endUs - bufStartUs) / frameDurationUs).toInt().coerceIn(firstFrame, totalFrames)
                                } else totalFrames

                                val frameCount = lastFrame - firstFrame
                                if (frameCount > 0) {
                                    outBuf.position(bufferInfo.offset + firstFrame * frameBytes)
                                    outBuf.limit(bufferInfo.offset + lastFrame * frameBytes)
                                    val shortBuf = outBuf.slice().order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                                    val mono = ShortArray(frameCount)
                                    if (channels == 1) {
                                        shortBuf.get(mono, 0, frameCount)
                                    } else {
                                        for (f in 0 until frameCount) {
                                            var sum = 0
                                            for (c in 0 until channels) {
                                                sum += shortBuf.get().toInt()
                                            }
                                            mono[f] = (sum / channels).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                                        }
                                    }
                                    val resampled = if (sampleRate == TARGET_SAMPLE_RATE) {
                                        mono
                                    } else {
                                        resampleLinear(mono, sampleRate, TARGET_SAMPLE_RATE)
                                    }
                                    outSamples.append(resampled)
                                }
                            }

                            if (bufStartUs >= endUs) {
                                outputDone = true
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }

            return outSamples.toShortArray()
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun resampleLinear(input: ShortArray, srcRate: Int, dstRate: Int): ShortArray {
        if (input.isEmpty() || srcRate <= 0 || srcRate == dstRate) return input
        val outLen = ((input.size.toLong() * dstRate) / srcRate).toInt().coerceAtLeast(1)
        val out = ShortArray(outLen)
        val ratio = srcRate.toDouble() / dstRate.toDouble()
        for (i in 0 until outLen) {
            val srcPos = i * ratio
            val idx0 = srcPos.toInt().coerceIn(0, input.size - 1)
            val idx1 = (idx0 + 1).coerceAtMost(input.size - 1)
            val frac = srcPos - idx0
            val sample = input[idx0] * (1.0 - frac) + input[idx1] * frac
            out[i] = sample.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun applyEdgeFade(samples: ShortArray, sampleRate: Int, fadeMs: Int) {
        val fadeSamples = ((sampleRate.toLong() * fadeMs) / 1000L).toInt().coerceAtMost(samples.size / 3)
        if (fadeSamples <= 1) return
        for (i in 0 until fadeSamples) {
            val gain = i.toFloat() / fadeSamples.toFloat()
            samples[i] = (samples[i] * gain).roundToInt().toShort()
            val tailIdx = samples.size - 1 - i
            samples[tailIdx] = (samples[tailIdx] * gain).roundToInt().toShort()
        }
    }

    private fun formatCompactStamp(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val mins = totalSec / 60L
        val secs = totalSec % 60L
        return "%02dm%02ds".format(mins, secs)
    }

    private fun pruneOldClips(dir: File) {
        val files = dir.listFiles()?.filter { it.isFile }?.sortedByDescending { it.lastModified() } ?: return
        if (files.size > MAX_CACHED_CLIPS) {
            files.drop(MAX_CACHED_CLIPS).forEach { runCatching { it.delete() } }
        }
    }

    private class ShortChunkAccumulator {
        private val chunks = ArrayList<ShortArray>(64)
        private var totalSize = 0

        fun append(chunk: ShortArray) {
            if (chunk.isEmpty()) return
            chunks.add(chunk)
            totalSize += chunk.size
        }

        fun toShortArray(): ShortArray {
            val result = ShortArray(totalSize)
            var pos = 0
            for (c in chunks) {
                System.arraycopy(c, 0, result, pos, c.size)
                pos += c.size
            }
            return result
        }
    }
}
