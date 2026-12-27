# Publishing Guide

> Do **not** publish packages or create public releases without explicit maintainer approval.

## Android AARs (`qr-core` & `qr-sdk`)

1. Bump `sdkVersion` in `android/build.gradle.kts` and update `CHANGELOG.md`.
2. Verify unit tests and release builds:
   ```bash
   cd android
   ./gradlew :qr-core:testDebugUnitTest :qr-sdk:testDebugUnitTest
   ./gradlew :qr-core:assembleRelease :qr-sdk:assembleRelease
   ```
3. Publish to local Maven repository for verification:
   ```bash
   ./gradlew :qr-core:publishReleasePublicationToMavenLocal :qr-sdk:publishReleasePublicationToMavenLocal
   ```
4. AAR outputs are generated at:
   - `android/qr-core/build/outputs/aar/qr-core-release.aar`
   - `android/qr-sdk/build/outputs/aar/qr-sdk-release.aar`

## Flutter Package (`websinaro_qr_plugin`)

1. Bump `version` in `flutter/websinaro_qr_plugin/pubspec.yaml` and `android/build.gradle.kts`.
2. For standalone `pub.dev` publishing, replace the monorepo `kotlin.srcDirs` reference in `flutter/websinaro_qr_plugin/android/build.gradle.kts` with the published Maven coordinate `implementation("com.websinaro.qr:qr-sdk:1.0.0")`.
3. Validate without publishing:
   ```bash
   cd flutter/websinaro_qr_plugin
   flutter pub get
   flutter analyze
   flutter test
   flutter pub publish --dry-run
   ```
