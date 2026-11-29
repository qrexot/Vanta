#include <jni.h>
#include <android/log.h>
#include <cstdio>
#include <cstring>
#include <vector>

extern "C" {
#include "shine/layer3.h"
}

#define MP3_LOG_TAG "VantaMp3"
#define MP3_LOGE(...) __android_log_print(ANDROID_LOG_ERROR, MP3_LOG_TAG, __VA_ARGS__)

extern "C" JNIEXPORT jboolean JNICALL
Java_com_stenograf_app_audio_NativeMp3Encoder_encodeMonoPcm16ToMp3(
    JNIEnv* env,
    jobject /* thiz */,
    jshortArray pcmArray,
    jint sampleRate,
    jint bitrateKbps,
    jstring outputPathStr
) {
    if (!pcmArray || !outputPathStr) return JNI_FALSE;

    const jsize totalSamples = env->GetArrayLength(pcmArray);
    if (totalSamples <= 0) return JNI_FALSE;

    const char* outPath = env->GetStringUTFChars(outputPathStr, nullptr);
    if (!outPath) return JNI_FALSE;

    shine_config_t config;
    std::memset(&config, 0, sizeof(config));
    shine_set_config_mpeg_defaults(&config.mpeg);
    config.wave.channels = PCM_MONO;
    config.wave.samplerate = sampleRate;
    config.mpeg.mode = MONO;
    config.mpeg.bitr = bitrateKbps;

    if (shine_check_config(config.wave.samplerate, config.mpeg.bitr) < 0) {
        MP3_LOGE("Unsupported Shine MP3 config: sr=%d bitrate=%d", sampleRate, bitrateKbps);
        env->ReleaseStringUTFChars(outputPathStr, outPath);
        return JNI_FALSE;
    }

    FILE* fp = std::fopen(outPath, "wb");
    if (!fp) {
        MP3_LOGE("Failed to open output MP3 file: %s", outPath);
        env->ReleaseStringUTFChars(outputPathStr, outPath);
        return JNI_FALSE;
    }

    shine_t s = shine_initialise(&config);
    if (!s) {
        MP3_LOGE("shine_initialise failed");
        std::fclose(fp);
        env->ReleaseStringUTFChars(outputPathStr, outPath);
        return JNI_FALSE;
    }

    const int samplesPerPass = shine_samples_per_pass(s);
    jshort* pcmPtr = env->GetShortArrayElements(pcmArray, nullptr);
    if (!pcmPtr) {
        shine_close(s);
        std::fclose(fp);
        env->ReleaseStringUTFChars(outputPathStr, outPath);
        return JNI_FALSE;
    }

    std::vector<int16_t> chunk(samplesPerPass, 0);
    bool ok = true;
    jsize offset = 0;

    while (offset < totalSamples) {
        const jsize remaining = totalSamples - offset;
        const int count = remaining < samplesPerPass ? static_cast<int>(remaining) : samplesPerPass;
        std::memcpy(chunk.data(), pcmPtr + offset, static_cast<size_t>(count) * sizeof(int16_t));
        if (count < samplesPerPass) {
            std::memset(chunk.data() + count, 0, static_cast<size_t>(samplesPerPass - count) * sizeof(int16_t));
        }

        int written = 0;
        unsigned char* data = shine_encode_buffer_interleaved(s, chunk.data(), &written);
        if (written > 0 && data != nullptr) {
            if (std::fwrite(data, 1, static_cast<size_t>(written), fp) != static_cast<size_t>(written)) {
                ok = false;
                break;
            }
        }
        offset += count;
    }

    if (ok) {
        int flushed = 0;
        unsigned char* tail = shine_flush(s, &flushed);
        if (flushed > 0 && tail != nullptr) {
            if (std::fwrite(tail, 1, static_cast<size_t>(flushed), fp) != static_cast<size_t>(flushed)) {
                ok = false;
            }
        }
    }

    env->ReleaseShortArrayElements(pcmArray, pcmPtr, JNI_ABORT);
    shine_close(s);
    std::fclose(fp);
    env->ReleaseStringUTFChars(outputPathStr, outPath);
    return ok ? JNI_TRUE : JNI_FALSE;
}
