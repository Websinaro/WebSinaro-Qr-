# Contributing to WebSinaro QR Plugin

Thank you for contributing!

## Development Workflow

1. Fork and create a feature branch from `main`.
2. Keep `android/qr-core`, `android/qr-sdk`, and `flutter/websinaro_qr_plugin` models and wire names synchronized.
3. Add or update unit tests for any new behavior.
4. Run all checks locally before opening a pull request:
   - Android: `./gradlew :qr-core:testDebugUnitTest :qr-sdk:testDebugUnitTest :qr-demo:assembleDebug`
   - Flutter: `flutter analyze && flutter test`
5. Never commit signing keys, `local.properties`, secrets, or generated build outputs.

## Versioning

We follow Semantic Versioning (`MAJOR.MINOR.PATCH`). Keep `android/build.gradle.kts` (`sdkVersion`), `flutter/websinaro_qr_plugin/pubspec.yaml`, `flutter/websinaro_qr_plugin/android/build.gradle.kts`, and `CHANGELOG.md` aligned.
