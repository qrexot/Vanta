package com.stenograf.app.audio

internal object NativeMp3Encoder {
    init {
        System.loadLibrary("tinyasr_jni")
    }

    external fun encodeMonoPcm16ToMp3(
        pcm: ShortArray,
        sampleRate: Int,
        bitrateKbps: Int,
        outputPath: String
    ): Boolean
}
