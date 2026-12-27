# API Reference

## Android (`com.websinaro.qr.core` & `com.websinaro.qr.sdk`)

### `QrScanner`
- `QrScanner(context, lifecycleOwner, previewView, config = QrConfig.defaults())`
- `start(onResult: QrScanListener)` / `start(onResult: (QrResult) -> Unit)`
- `stop()`
- `release()`
- `setTorch(enabled: Boolean)`
- `switchCamera()`
- `setCameraFacing(facing: QrCameraFacing)`
- `resetDuplicateFilter()`
- `setErrorListener(listener: QrErrorListener?): QrScanner`
- `setStateListener(listener: QrStateListener?): QrScanner`
- Properties: `state: QrScannerState`, `cameraFacing: QrCameraFacing`, `isTorchEnabled: Boolean`

### `QrImageScanner`
- `suspend scanUri(context, uri, config): List<QrResult>`
- `suspend scanFilePath(path, config): List<QrResult>`
- `suspend scanBitmap(bitmap, config): List<QrResult>`
- `scanUriAsync(context, uri, config, onSuccess, onError)`
- `scanFilePathAsync(path, config, onSuccess, onError)`

### `QrConfig`
| Field | Type | Default |
| --- | --- | --- |
| `supportedFormats` | `Set<QrFormat>` | `{QR_CODE}` |
| `scanMode` | `QrScanMode` | `CONTINUOUS` |
| `cameraFacing` | `QrCameraFacing` | `BACK` |
| `duplicateTimeoutMs` | `Long` | `1500` |
| `enableDuplicateFilter` | `Boolean` | `true` |
| `enableTorchByDefault` | `Boolean` | `false` |
| `enableAutoFocus` | `Boolean` | `true` |
| `enableTapToFocus` | `Boolean` | `true` |

### `QrErrorCode`
`permission_denied`, `camera_unavailable`, `camera_start_failed`, `torch_unavailable`, `session_already_active`, `scanner_released`, `invalid_image`, `detection_failed`, `invalid_config`, `unknown`.

## Flutter (`package:websinaro_qr_plugin/websinaro_qr_plugin.dart`)

### Platform Channels
| Channel | Purpose |
| --- | --- |
| `com.websinaro.qr/methods` | Control commands (`hasCameraPermission`, `requestCameraPermission`, `start`, `stop`, `setTorch`, `switchCamera`, `resetDuplicateFilter`, `scanImagePath`, `release`) |
| `com.websinaro.qr/results` | Broadcast `EventChannel` emitting serialized `QrResult` maps and `QrError` errors |
| `com.websinaro.qr/state` | Broadcast `EventChannel` emitting `QrScannerState` wire names |
| `com.websinaro.qr/preview` | Android `PlatformView` embedding CameraX `PreviewView` |

### `QrScannerController`
- `Stream<QrResult> get results`
- `Stream<QrScannerState> get states`
- `Future<bool> hasCameraPermission()`
- `Future<bool> requestCameraPermission()`
- `Future<void> start({QrConfig config = const QrConfig()})`
- `Future<void> stop()`
- `Future<void> setTorch(bool enabled)`
- `Future<void> switchCamera()`
- `Future<void> resetDuplicateFilter()`
- `Future<List<QrResult>> scanImagePath(String path, {QrConfig config = const QrConfig()})`
- `Future<void> dispose()`
