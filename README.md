# WebSinaro QR Plugin

A **headless, privacy-first QR & barcode scanning SDK** for native Android (Kotlin & Java) and Flutter, powered by **CameraX** and **on-device Google ML Kit Barcode Scanning**.

Every consuming application (including QazvuWork and future WebSinaro apps) owns and designs its own scanner UI. No mandatory overlays, no telemetry, no cloud uploads, and no automatic action execution.

## Architecture

```mermaid
flowchart TB
    subgraph Apps["Consuming Applications"]
        KA["Native Android (Kotlin / Java)"]
        FA["Flutter App (Dart)"]
    end

    subgraph FlutterLayer["flutter/websinaro_qr_plugin"]
        DC["QrScannerController & QrScannerPreview"]
        MC["MethodChannel / EventChannel / PlatformView"]
        KP["WebSinaroQrPlugin.kt"]
    end

    subgraph AndroidSDK["android/qr-sdk"]
        QS["QrScanner (Headless Engine)"]
        QI["QrImageScanner (Offline Gallery)"]
        CC["CameraController (CameraX 1.4.1)"]
        MA["MlKitBarcodeAnalyzer (ML Kit 17.3.0)"]
    end

    subgraph Core["android/qr-core"]
        MD["Models & QrConfig"]
        PP["QrPayloadParser"]
        DF["DuplicateScanFilter"]
        SR["QrResultSerializer"]
    end

    KA --> QS
    KA --> QI
    FA --> DC --> MC --> KP
    KP --> QS
    KP --> QI
    QS --> CC
    QS --> MA
    QS --> Core
    QI --> Core
    MA --> Core
```

## Features

- **Real-time on-device detection** via bundled ML Kit Barcode Scanning (offline capable).
- **Headless camera preview**: Host apps control `PreviewView` (Android) or `QrScannerPreview` (Flutter) and all overlays.
- **Scan modes**: Continuous scanning and single-result mode (auto-stops after first emission).
- **Duplicate detection prevention** with configurable timeout window and manual reset.
- **Camera controls**: Back/front camera support, camera switching, torch/flash control, autofocus, tap-to-focus, lifecycle-aware cleanup, and hardware availability checks.
- **Structured payload parsing**: URLs, plain text, Wi-Fi credentials, email (`mailto:`, `MATMSG:`, bare), phone (`tel:`), SMS (`smsto:`, `sms:`), vCard contacts, geo coordinates, calendar events (`VEVENT`/`VCALENDAR`), and unknown payloads — with `rawValue` always preserved.
- **Offline gallery image scanning**: Scan `Uri`, `Bitmap`, or file path without camera permission.
- **Privacy-first**: Zero network calls, zero analytics, zero automatic URL/intent launching, zero scan history retention.

## Technology Stack

| Layer | Technologies |
| --- | --- |
| Android Core (`qr-core`) | Kotlin 2.1.20, AndroidX Annotation 1.9.1, JUnit 4.13.2 |
| Android SDK (`qr-sdk`) | CameraX 1.4.1, ML Kit Barcode Scanning 17.3.0, Coroutines 1.9.0, Lifecycle 2.8.7, AGP 8.9.1 |
| Flutter Plugin | Dart >=3.3.0 (null-safe), Flutter >=3.19.0, MethodChannel, EventChannel, Android PlatformView |
| Min / Target SDK | `minSdk = 24`, `compileSdk = 35`, `targetSdk = 35`, Java 17 |

## Installation

### Native Android (Gradle Kotlin DSL)

Publish locally first (or include `:qr-core` and `:qr-sdk` as composite modules):

```bash
cd android
./gradlew :qr-core:publishReleasePublicationToMavenLocal :qr-sdk:publishReleasePublicationToMavenLocal
```

Then add to your app's `build.gradle.kts`:

```kotlin
repositories {
    mavenLocal()
    google()
    mavenCentral()
}

dependencies {
    implementation("com.websinaro.qr:qr-sdk:1.0.0")
}
```

### Flutter

Add a path or git dependency in `pubspec.yaml`:

```yaml
dependencies:
  websinaro_qr_plugin:
    path: ../WebSinaro-QR-Plugin/flutter/websinaro_qr_plugin
```

> **Note:** On Android, your Flutter `MainActivity` must extend `FlutterFragmentActivity` so CameraX receives a `LifecycleOwner`.

## Quick Start

### Kotlin

```kotlin
val scanner = QrScanner(
    context = this,
    lifecycleOwner = this,
    previewView = previewView,
    config = QrConfig(scanMode = QrScanMode.CONTINUOUS, duplicateTimeoutMs = 1_500L),
)
scanner.start { result ->
    println(result.content)
    println(result.type)
}
scanner.setTorch(true)
scanner.switchCamera()
scanner.stop()
scanner.release()
```

### Java

See [`examples/java/JavaScannerExample.java`](examples/java/JavaScannerExample.java) and [`docs/ANDROID_INTEGRATION.md`](docs/ANDROID_INTEGRATION.md).

### Flutter

```dart
final controller = QrScannerController();

await controller.start();

controller.results.listen((result) {
  debugPrint('${result.type}: ${result.content}');
});
```

Place `const QrScannerPreview()` inside any widget tree (`Stack`, `SizedBox`, `ClipRRect`, etc.). See [`docs/FLUTTER_INTEGRATION.md`](docs/FLUTTER_INTEGRATION.md).

## Permissions

The SDK declares `android.permission.CAMERA` and marks camera hardware features as `android:required="false"` so gallery-only scanning works on devices without cameras. Consuming apps are responsible for requesting runtime camera permission before calling `start()`.

## Supported Barcode Formats

`QR_CODE` (default), `AZTEC`, `DATA_MATRIX`, `PDF417`, `CODE_128`, `CODE_39`, `CODE_93`, `CODABAR`, `EAN_13`, `EAN_8`, `ITF`, `UPC_A`, `UPC_E`.

## Privacy

- All barcode detection runs locally on the device.
- Camera frames and decoded values are never uploaded or logged by the SDK.
- No analytics or tracking libraries are included.
- `DuplicateScanFilter` stores only the single most recent string and timestamp in memory.

## Build & Test Commands

```bash
# Android unit tests
cd android
./gradlew :qr-core:testDebugUnitTest :qr-sdk:testDebugUnitTest

# Build Android AARs and demo APK
./gradlew :qr-core:assembleRelease :qr-sdk:assembleRelease :qr-demo:assembleDebug

# Flutter analyze, test & example build
cd ../flutter/websinaro_qr_plugin
flutter pub get
flutter analyze
flutter test
cd example && flutter build apk --debug
```

## Documentation

- [Android Integration Guide](docs/ANDROID_INTEGRATION.md)
- [Flutter Integration Guide](docs/FLUTTER_INTEGRATION.md)
- [API Reference](docs/API_REFERENCE.md)
- [Architecture Overview](docs/ARCHITECTURE.md)
- [Troubleshooting](docs/TROUBLESHOOTING.md)
- [Publishing Guide](docs/PUBLISHING.md)

## Versioning & License

Semantic Versioning (`1.0.0`). See [CHANGELOG.md](CHANGELOG.md) and [LICENSE](LICENSE) (MIT).
