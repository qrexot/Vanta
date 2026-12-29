package com.stenograf.app.audio

import com.stenograf.app.data.model.AudioFormat
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

class CaptureRecoveryTest {
    @get:Rule val files = TemporaryFolder()

    private val original get() = File(files.root, "rec_test.m4a")
    private val spool get() = File(files.root, "rec_test.asr16k.pcm")

    @Test fun unfinishedM4aBecomesPlayableWavWithoutOverwritingInputs() {
        original.writeBytes(ByteArray(100) { 7 })
        val pcm = ByteArray(160_001) { it.toByte() }
        spool.writeBytes(pcm)
        val audio = requireNotNull(CaptureRecovery.resolve(original, AudioFormat.M4A_48K, spool) { null })
        assertTrue(audio.fromBackup)
        assertEquals(5_000L, audio.durationMs)
        assertEquals(AudioFormat.WAV_16K, audio.format)
        assertEquals(16_000, WavHelper.monoPcm16SampleRate(audio.file))
        val wav = audio.file.readBytes()
        val header = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(wav.size - 8, header.getInt(4))
        assertEquals(160_000, header.getInt(40))
        assertArrayEquals(pcm.copyOf(160_000), wav.copyOfRange(44, wav.size))
        assertArrayEquals(ByteArray(100) { 7 }, original.readBytes())
        assertArrayEquals(pcm, spool.readBytes())
        val retry = CaptureRecovery.resolve(original, AudioFormat.M4A_48K, spool) { null }
        assertEquals(audio, retry)
        assertFalse(files.root.listFiles().orEmpty().any { it.name.endsWith(".part") })
    }

    @Test fun keepGoodAacWithEncoderPadding() {
        original.writeBytes(byteArrayOf(9))
        spool.writeBytes(ByteArray(32_000))
        val output = CaptureRecovery.resolve(original, AudioFormat.M4A_48K, spool) { 1_024L }
        assertEquals(original, output?.file)
        assertFalse(requireNotNull(output).fromBackup)
    }

    @Test fun useLongerBackupWhenEncoderStoppedMidRecording() {
        original.writeBytes(byteArrayOf(9))
        spool.writeBytes(ByteArray(96_000))
        val output = CaptureRecovery.resolve(original, AudioFormat.M4A_48K, spool) { 1_000L }
        assertEquals(3_000L, output?.durationMs)
        assertTrue(requireNotNull(output).fromBackup)
    }

    @Test fun repairShortWavAndKeepActualHardwareRate() {
        val wav = files.newFile("rec_test.wav")
        wav.writeBytes(WavHelper.createHeader(44_100) + ByteArray(8_821) { 5 })
        val output = CaptureRecovery.resolve(wav, AudioFormat.WAV_48K, spool) { error("not AAC") }
        assertEquals(100L, output?.durationMs)
        assertEquals(8_864L, wav.length())
        assertEquals(44_100, WavHelper.monoPcm16SampleRate(wav))
        assertEquals(8_820, ByteBuffer.wrap(wav.readBytes()).order(ByteOrder.LITTLE_ENDIAN).getInt(40))
    }

    @Test fun mendTornFormatFieldsEvenWhenRiffMagicIsIntact() {
        val wav = files.newFile("rec_test.wav")
        wav.writeBytes(WavHelper.createHeader(16_000).apply { this[36] = 0 } + byteArrayOf(1, 2))
        val output = CaptureRecovery.resolve(wav, AudioFormat.WAV_16K, spool) { error("not AAC") }
        assertEquals(1L, output?.durationMs)
        assertEquals(16_000, WavHelper.monoPcm16SampleRate(wav))
        assertArrayEquals(byteArrayOf(1, 2), wav.readBytes().takeLast(2).toByteArray())
    }

    @Test fun recoverMissingOrHeaderOnlyWavFromCheckpoint() {
        val wav = File(files.root, "rec_test.wav")
        spool.writeBytes(ByteArray(32_000))
        assertTrue(requireNotNull(CaptureRecovery.resolve(wav, AudioFormat.WAV_16K, spool) { null }).fromBackup)
        wav.writeBytes(WavHelper.createHeader(48_000))
        assertEquals(1_000L, CaptureRecovery.resolve(wav, AudioFormat.WAV_48K, spool) { null }?.durationMs)
    }

    @Test fun noPlayableAudioForEmptyOrAliasedFiles() {
        original.writeBytes(ByteArray(128))
        assertNull(CaptureRecovery.resolve(original, AudioFormat.M4A_48K, original) { null })
        assertNull(CaptureRecovery.resolve(original, AudioFormat.M4A_48K, spool) { 0L })
        spool.writeBytes(byteArrayOf(1))
        assertNull(CaptureRecovery.resolve(original, AudioFormat.M4A_48K, spool) { null })
        assertEquals(0L, CaptureRecovery.backupBytes(spool, spool))
    }
}
