package com.stenograf.app.audio

import com.stenograf.app.data.model.AudioFormat
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Only files owned by a microphone session belong here. Never rewrite imported media. */
internal object CaptureRecovery {
    data class Audio(val file: File, val format: AudioFormat, val durationMs: Long, val fromBackup: Boolean = false)

    fun backupBytes(original: File, spool: File): Long =
        if (spool.isFile && spool.name.endsWith(".asr16k.pcm") && spool.canonicalFile != original.canonicalFile &&
            spool.canonicalFile.parentFile == original.canonicalFile.parentFile
        ) spool.length() and -2L else 0L

    /** Prefer the full-rate original. A process death may leave an M4A without a sample table. */
    fun resolve(
        original: File,
        format: AudioFormat,
        spool: File,
        probeM4a: (File) -> Long?
    ): Audio? {
        val bytes = backupBytes(original, spool)
        val source = when {
            !original.isFile || original.length() == 0L -> null
            format == AudioFormat.M4A_48K -> probeM4a(original)?.takeIf { it > 0L }?.let {
                Audio(original, format, it)
            }
            original.length() < WavHelper.HEADER_SIZE + 2L -> null
            else -> {
                val rate = WavHelper.monoPcm16SampleRate(original)
                    ?: if (format == AudioFormat.WAV_48K) 48_000 else 16_000
                val length = WavHelper.repairHeaderFromFileLength(original, rate)
                Audio(original, format, (length * 500L / rate).coerceAtLeast(1L))
            }
        }
        if (bytes == 0L || (source != null && bytes / 32L <= source.durationMs + 250L)) return source

        // The PCM checkpoint is 16 kHz mono even when the primary codec is AAC at 48 kHz.
        // Publish only a complete file. Keep the original and checkpoint until Room commits.
        val target = File(original.parentFile, original.name + ".recovered.wav")
        val staging = File.createTempFile("recover-", ".part", original.parentFile)
        try {
            if (bytes > 0xffffffffL - 36L) throw IOException("Recording exceeds the RIFF size limit")
            FileOutputStream(staging).use { out ->
                out.write(WavHelper.createHeader(16_000, dataSize = bytes))
                spool.inputStream().use { input ->
                    val buffer = ByteArray(64 * 1024)
                    var left = bytes
                    while (left > 0L) {
                        val n = input.read(buffer, 0, minOf(buffer.size.toLong(), left).toInt())
                        if (n <= 0) throw IOException("Incomplete recording checkpoint")
                        out.write(buffer, 0, n)
                        left -= n
                    }
                }
                out.fd.sync()
            }
            Files.move(staging.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            return Audio(target, AudioFormat.WAV_16K, (bytes / 32L).coerceAtLeast(1L), fromBackup = true)
        } finally {
            staging.delete()
        }
    }
}
