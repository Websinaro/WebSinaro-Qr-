import org.jetbrains.kotlin.gradle.dsl.JvmTarget

group = "com.websinaro.qr.flutter"
version = "1.0.0"

plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

val useMonorepoSources: Boolean = providers
    .gradleProperty("websinaro.useMonorepoSources")
    .map { it.equals("true", ignoreCase = true) }
    .getOrElse(false)

android {
    namespace = "com.websinaro.qr.flutter"
    compileSdk = 35

    defaultConfig {
        minSdk = 24
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    if (useMonorepoSources) {
        sourceSets {
            // Optional opt-in for monorepo development/CI without publishing to Maven Local first.
            // Standalone pub.dev releases use the Maven coordinate dependency below.
            getByName("main") {
                kotlin.srcDirs(
                    "src/main/kotlin",
                    "../../../android/qr-core/src/main/kotlin",
                    "../../../android/qr-sdk/src/main/kotlin",
                )
            }
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation("org.jetbrains.kotlin:kotlin-stdlib:2.1.20")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.annotation:annotation:1.9.1")
    implementation("androidx.lifecycle:lifecycle-common-java8:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")

    if (!useMonorepoSources) {
        // Standalone distributable release dependency (pulls qr-core transitively).
        implementation("com.websinaro.qr:qr-sdk:1.0.0")
    } else {
        val cameraXVersion = "1.4.1"
        implementation("androidx.camera:camera-view:$cameraXVersion")
        implementation("androidx.camera:camera-core:$cameraXVersion")
        implementation("androidx.camera:camera-camera2:$cameraXVersion")
        implementation("androidx.camera:camera-lifecycle:$cameraXVersion")
        implementation("com.google.mlkit:barcode-scanning:17.3.0")
    }
}
