plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
}

val rebuildNative = providers.gradleProperty("rebuildNative").orNull == "true"

android {
    namespace = "com.stenograf.app"
    compileSdk = 35
    if (rebuildNative) ndkVersion = "27.2.12479018"

    defaultConfig {
        // Use -PvantaParallel=true to install beside builds with a different signing key.
        val parallel = providers.gradleProperty("vantaParallel").orNull == "true"
        applicationId = if (parallel) "com.stenograf.app.parallel" else "com.stenograf.app"
        manifestPlaceholders["launcherName"] = if (parallel) "Vanta 1.3.14" else "@string/app_name"
        minSdk = 26
        targetSdk = 35
        versionCode = 19
        versionName = "1.3.14"

        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64")
        }

        if (rebuildNative) externalNativeBuild {
            cmake {
                cppFlags += listOf("-std=c++17", "-O3", "-Wall")
                arguments += "-DONNX_HEADERS=${layout.buildDirectory.dir("generated/onnxruntime/headers").get().asFile.invariantSeparatorsPath}"
            }
        }
    }

    val signingStore = providers.environmentVariable("VANTA_STORE").orNull
    if (!signingStore.isNullOrBlank()) {
        signingConfigs.create("vanta") {
            storeFile = file(signingStore)
            storePassword = providers.environmentVariable("VANTA_PASS").get()
            keyAlias = "vanta"
            keyPassword = storePassword
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.findByName("vanta") ?: signingConfigs.getByName("debug")
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    if (rebuildNative) sourceSets.getByName("main").jniLibs.setSrcDirs(emptyList<String>())
    if (rebuildNative) externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    androidResources {
        noCompress += listOf("gzip", "gz", "tzf", "onnx")
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
            excludes += setOf("**/libsherpa-onnx-c-api.so", "**/libsherpa-onnx-cxx-api.so")
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

// Compile against the ONNX C API. Sherpa already supplies the runtime for all APK ABIs.
val onnxHeadersArtifact by configurations.creating {
    isTransitive = false
}
val extractOnnxHeaders by tasks.registering(Sync::class) {
    from({ zipTree(onnxHeadersArtifact.singleFile) }) {
        include("headers/**")
    }
    into(layout.buildDirectory.dir("generated/onnxruntime"))
}
tasks.configureEach {
    if (name.startsWith("configureCMake") || name.startsWith("buildCMake")) {
        dependsOn(extractOnnxHeaders)
    }
}

dependencies {
    onnxHeadersArtifact("com.microsoft.onnxruntime:onnxruntime-android:1.28.0@aar")
    implementation(files("libs/sherpa-onnx-2.0.3.aar"))
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-service:2.8.7")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.8.3")

    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")

    testImplementation("junit:junit:4.13.2")
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
