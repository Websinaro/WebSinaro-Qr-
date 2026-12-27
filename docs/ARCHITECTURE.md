# Architecture Overview

## Design Principles

1. **Headless by design:** Neither `qr-sdk` nor `websinaro_qr_plugin` renders any built-in scanner UI, overlay frame, or toolbar. Consuming apps control the entire user experience.
2. **Single scanning engine:** `android/qr-core` holds pure Kotlin models, parsing, duplicate filtering, and serialization. `android/qr-sdk` wraps CameraX and ML Kit. The Flutter plugin bridges directly into `qr-sdk` and `qr-core` so behavior stays identical across native Android and Flutter.
3. **Strict lifecycle ownership:** `QrScanner` tracks its state atomically (`IDLE → STARTING → SCANNING → STOPPED → RELEASED`), blocks duplicate sessions, closes every `ImageProxy` on completion, uses `STRATEGY_KEEP_ONLY_LATEST` backpressure with single-flight processing, and unbinds automatically on `ON_DESTROY`.
4. **Offline & privacy-first:** Detection runs solely via ML Kit on device. No network permission is requested. No scan history is persisted.
5. **Action-free parsing:** `QrPayloadParser` structures raw payloads without launching URLs, dialers, Wi-Fi settings, or external intents.
