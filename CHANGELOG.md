# Changelog

All notable changes to **WebSinaro QR Plugin** will be documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0] - 2026-12-27

### Added
- **Android Core (`qr-core`)**: Pure Kotlin models (`QrFormat`, `QrContentType`, `QrScanMode`, `QrCameraFacing`, `QrScannerState`, `QrConfig`, `QrPayload`, `QrResult`, `QrError`), `QrPayloadParser`, thread-safe `DuplicateScanFilter`, and `QrResultSerializer`.
- **Android SDK (`qr-sdk`)**: Headless `QrScanner` powered by CameraX 1.4.1 and on-device ML Kit Barcode Scanning 17.3.0, plus camera-free `QrImageScanner`, `QrPermissions`, and `QrCameraAvailability`.
- **Native Android Demo (`qr-demo`)**: Minimal UI app demonstrating start/stop, torch toggle, camera switch, gallery image scan, and clipboard copy.
- **Flutter Plugin (`websinaro_qr_plugin`)**: Null-safe Dart API (`QrScannerController`, `QrScannerPreview`, typed `QrPayload` models) backed by Android Kotlin `MethodChannel`, `EventChannel`, and CameraX `PlatformView`.
- **Flutter Demo (`example`)**: App consuming only the public plugin API.
- **Unit & Instrumented Tests**: JUnit tests for `qr-core` and `qr-sdk`, Android instrumented tests for `QrImageScanner`, and Flutter unit/method-channel tests.
- **Documentation & CI**: Full integration guides, API reference, architecture overview, troubleshooting, publishing guide, and GitHub Actions workflows.
