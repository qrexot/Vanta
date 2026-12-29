cmake_minimum_required(VERSION 3.22.1)
project(tinyasr_jni LANGUAGES C CXX)

set(TINYASR_LIB_DIR "${CMAKE_CURRENT_SOURCE_DIR}/prebuilt/${ANDROID_ABI}")

add_library(tinyasr STATIC IMPORTED)
set_target_properties(tinyasr PROPERTIES
    IMPORTED_LOCATION "${TINYASR_LIB_DIR}/libtinyasr.a"
)

set(SHINE_SOURCES
    shine/bitstream.c
    shine/huffman.c
    shine/l3bitstream.c
    shine/l3loop.c
    shine/l3mdct.c
    shine/l3subband.c
    shine/layer3.c
    shine/reservoir.c
    shine/tables.c
)

add_library(tinyasr_jni SHARED
    tinyasr_jni.cpp
    audio_onnx_jni.cpp
    gigaam_v4_jni.cpp
    mp3_encoder_jni.cpp
    ${SHINE_SOURCES}
)

target_include_directories(tinyasr_jni PRIVATE
    "${CMAKE_CURRENT_SOURCE_DIR}/../../../../native/tinyasr/include"
    "${CMAKE_CURRENT_SOURCE_DIR}/shine"
    "${ONNX_HEADERS}"
)

target_link_libraries(tinyasr_jni
    tinyasr
    log
    android
    m
    dl
)

# NDK r27 defaults to 4 KiB segments. Keep JNI loadable on 16 KiB Android devices.
if(ANDROID_ABI STREQUAL "arm64-v8a" OR ANDROID_ABI STREQUAL "x86_64")
    target_link_options(tinyasr_jni PRIVATE
        "-Wl,-z,max-page-size=16384"
        "-Wl,-z,common-page-size=16384")
endif()
