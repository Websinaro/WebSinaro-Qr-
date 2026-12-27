# Flutter Integration Guide

## 1. Add Dependency

```yaml
dependencies:
  websinaro_qr_plugin:
    path: ../WebSinaro-QR-Plugin/flutter/websinaro_qr_plugin
```

Run:

```bash
flutter pub get
```

## 2. Configure Android Host Activity

CameraX requires a `LifecycleOwner`. Update your app's `android/app/src/main/kotlin/.../MainActivity.kt`:

```kotlin
import io.flutter.embedding.android.FlutterFragmentActivity

class MainActivity : FlutterFragmentActivity()
```

## 3. Embed Preview and Control Scanner

```dart
final controller = QrScannerController();

// Listen for results
final subscription = controller.results.listen((result) {
  debugPrint('${result.type.wireName}: ${result.content}');
});

// Request permission and start
if (!await controller.hasCameraPermission()) {
  final granted = await controller.requestCameraPermission();
  if (!granted) return;
}

await controller.start(
  config: const QrConfig(
    scanMode: QrScanMode.continuous,
    duplicateTimeoutMs: 1500,
  ),
);
```

Embed `const QrScannerPreview()` anywhere in your widget tree:

```dart
Stack(
  children: [
    const Positioned.fill(child: QrScannerPreview()),
    // Your custom overlay UI here
  ],
)
```

## 4. Controls & Image Scanning

```dart
await controller.setTorch(true);
await controller.switchCamera();
await controller.resetDuplicateFilter();

final results = await controller.scanImagePath('/path/to/qr.png');
```

## 5. Disposal

Always cancel stream subscriptions and dispose the controller in `State.dispose()`:

```dart
@override
void dispose() {
  _subscription.cancel();
  _controller.dispose();
  super.dispose();
}
```
