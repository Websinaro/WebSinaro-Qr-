# Troubleshooting

## `permission_denied` when calling `start()`
Ensure `CAMERA` permission is declared in your app manifest and granted at runtime before calling `start()`.

## `camera_start_failed: QrScannerPreview widget must be mounted before calling start()`
In Flutter, wait until `QrScannerPreview` is in the widget tree (or invoke `start()` from `onPlatformViewCreated` or a user button tap after the first frame).

## `camera_start_failed: Host Activity must implement LifecycleOwner`
In Flutter Android apps, make sure `MainActivity` extends `FlutterFragmentActivity` instead of `FlutterActivity`.

## `torch_unavailable`
The currently active lens (e.g., most front-facing cameras or emulators) has no flash unit. Call `QrCameraAvailability.hasFlashUnit(context)` before enabling torch UI if needed.

## `session_already_active`
`start()` was called while the scanner is already `STARTING` or `SCANNING`. Call `stop()` before starting a new session.

## `scanner_released`
`release()` (Android) or `dispose()` (Flutter) has already been called. Instantiate a new `QrScanner` / `QrScannerController`.

## Hardware-Dependent Tests
Camera preview rendering, autofocus, tap-to-focus, torch hardware toggle, front/back lens switching, and live optical QR decode latency must be verified on a physical Android device.
