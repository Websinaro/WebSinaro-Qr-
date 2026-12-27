# Security, Safety & Privacy Hardening

This document summarizes the production safety guarantees built into **WebSinaro QR Plugin**.

## Privacy & Data Minimization
- **100% on-device detection:** Uses bundled ML Kit Barcode Scanning. Zero network permissions, zero frame uploads, zero analytics.
- **No action execution:** `QrPayloadParser` only structures strings; it never opens URLs, dials numbers, joins Wi-Fi networks, or launches intents.
- **No history retention:** `DuplicateScanFilter` stores only the single most recent scanned string and timestamp, and `QrScanner.stop()` / `release()` immediately clears it.
- **Log-safe credential masking:** `QrPayload.Wifi.toString()` (Kotlin) and `QrWifiPayload.toString()` (Dart) mask passwords as `***` to prevent accidental credential leaks in logs or crash reporters.

## Input Validation & DoS Protection
- **Parser bounds (`QrPayloadParser`):**
  - Rejects raw payloads exceeding `16,384` characters (`MAX_RAW_LENGTH`).
  - Caps structured vCard/iCalendar lines (`200`), query parameters (`32`), and multi-value vCard fields (`20` phones/emails/URLs).
  - Uses explicit URL scheme allowlist (`http`, `https`, `ftp`) and rejects `javascript:`, `file:`, and arbitrary custom schemes from being classified as `QrPayload.Url`.
  - Validates geographic coordinates are finite and within `[-90, 90]` / `[-180, 180]`.
  - Uses non-backtracking candidate checks before matching email/URL strings to mitigate ReDoS.
- **Offline image decoding bounds (`QrImageScanner`):**
  - Enforces a `25 MB` file-size limit (`MAX_IMAGE_FILE_BYTES`).
  - Reads image dimensions first (`inJustDecodeBounds = true`) and computes power-of-two `inSampleSize` downsampling to keep decoded bitmaps within `2048 px` max dimension (`MAX_IMAGE_DIMENSION`).
  - Catches `OutOfMemoryError` and `SecurityException`, mapping them cleanly to `QrError`.
  - Uses `AtomicBoolean` single-close guards around ML Kit scanner instances and guaranteed `bitmap.recycle()` on completion.

## Concurrency, Lifecycle & Crash Safety
- **Generation-guarded CameraX binding (`CameraController`):** Uses an `AtomicLong` generation token so stale async `ProcessCameraProvider` listeners cannot re-bind a camera after `unbind()`, `switchCamera()`, or `release()`.
- **Non-blocking teardown:** `CameraController.release()` shuts down the analyzer executor without blocking the Android main thread to prevent ANRs.
- **Flutter main-thread safety (`WebSinaroQrPlugin`):**
  - Runs offline file decoding on `Dispatchers.IO`.
  - Marshals all `EventSink` callbacks (`results`, `error`, `state`) onto the Android main thread inside guarded handlers.
  - Completes any pending permission request with `permission_denied` if the Activity or Flutter engine detaches mid-prompt, preventing hung Dart `Future`s.
- **Safe `dispose()`:** Dart `QrScannerController.dispose()` catches both `PlatformException` and `MissingPluginException` during engine detach or headless testing.

## Host App Responsibilities
1. Treat every scanned `rawValue` and parsed field as **untrusted user input** before displaying in HTML/WebViews, executing SQL, or opening external links.
2. Confirm with the user before opening URLs, dialing phone numbers, or connecting to Wi-Fi networks.
3. Keep `minSdk >= 24`, request `CAMERA` runtime permission responsibly, and test camera hardware paths on physical devices.
