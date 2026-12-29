package com.stenograf.app.audio

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

object WavHelper {
    const val HEADER_SIZE = 44

    /** Check the fixed-layout mono PCM16 header used by the recorder before bypassing the decoder. */
    fun monoPcm16SampleRate(file: File): Int? {
        if (!file.isFile || file.length() < HEADER_SIZE) return null
        return runCatching {
            val bytes = ByteArray(HEADER_SIZE)
            RandomAccessFile(file, "r").use { it.readFully(bytes) }
            val header = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            if (String(bytes, 0, 4, Charsets.US_ASCII) != "RIFF" ||
                String(bytes, 8, 8, Charsets.US_ASCII) != "WAVEfmt " ||
                String(bytes, 36, 4, Charsets.US_ASCII) != "data" ||
                header.getInt(16) != 16 || header.getShort(20).toInt() != 1 ||
                header.getShort(22).toInt() != 1 || header.getShort(32).toInt() != 2 ||
                header.getShort(34).toInt() != 16
            ) null else header.getInt(24).takeIf { it > 0 }
        }.getOrNull()
    }

    fun createHeader(sampleRate: Int, channels: Int = 1, bitsPerSample: Int = 16, dataSize: Long = 0L): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val riffSize = (36L + dataSize).coerceAtMost(0xFFFFFFFFL).toInt()
        val dataChunkSize = dataSize.coerceAtMost(0xFFFFFFFFL).toInt()

        val buffer = ByteBuffer.allocate(HEADER_SIZE).order(ByteOrder.LITTLE_ENDIAN)
        buffer.put("RIFF".toByteArray(Charsets.US_ASCII))
        buffer.putInt(riffSize)
        buffer.put("WAVE".toByteArray(Charsets.US_ASCII))
        buffer.put("fmt ".toByteArray(Charsets.US_ASCII))
        buffer.putInt(16) // PCM fmt chunk size
        buffer.putShort(1.toShort()) // AudioFormat = 1 (PCM)
        buffer.putShort(channels.toShort())
        buffer.putInt(sampleRate)
        buffer.putInt(byteRate)
        buffer.putShort(blockAlign.toShort())
        buffer.putShort(bitsPerSample.toShort())
        buffer.put("data".toByteArray(Charsets.US_ASCII))
        buffer.putInt(dataChunkSize)
        return buffer.array()
    }

    fun updateHeaderSizes(file: File, dataBytes: Long) {
        if (!file.exists() || file.length() < HEADER_SIZE) return
        val riffSize = (36L + dataBytes).coerceAtMost(0xFFFFFFFFL).toInt()
        val dataSize = dataBytes.coerceAtMost(0xFFFFFFFFL).toInt()
        RandomAccessFile(file, "rw").use { raf ->
            val intBuf = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN)
            intBuf.putInt(riffSize)
            raf.seek(4)
            raf.write(intBuf.array())

            intBuf.clear()
            intBuf.putInt(dataSize)
            raf.seek(40)
            raf.write(intBuf.array())
        }
    }

    fun repairHeaderFromFileLength(file: File, defaultSampleRate: Int = 16_000, channels: Int = 1): Long {
        if (!file.exists()) return 0L
        val len = file.length()
        if (len < HEADER_SIZE) return 0L
        require(channels > 0)
        val stride = channels * 2L
        val dataBytes = (len - HEADER_SIZE) / stride * stride
        // The recorder uses a fixed header. Rebuild every field, including a torn fmt/data chunk.
        RandomAccessFile(file, "rw").use { raf ->
            if (len != HEADER_SIZE + dataBytes) raf.setLength(HEADER_SIZE + dataBytes)
            raf.write(createHeader(defaultSampleRate, channels, 16, dataBytes))
        }
        return dataBytes
    }
}
