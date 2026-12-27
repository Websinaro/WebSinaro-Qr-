# Android Integration Guide (Kotlin & Java)

## 1. Add the SDK Dependency

Publish to Maven Local from this repository:

```bash
cd android
./gradlew :qr-core:publishReleasePublicationToMavenLocal :qr-sdk:publishReleasePublicationToMavenLocal
```

Or include `qr-core` and `qr-sdk` in your `settings.gradle.kts`, then add:

```kotlin
dependencies {
    implementation("com.websinaro.qr:qr-sdk:1.0.0")
}
```

## 2. Add a `PreviewView` to Your Layout

The SDK is headless. Place an `androidx.camera.view.PreviewView` anywhere in your XML layout or Compose `AndroidView`:

```xml
<androidx.camera.view.PreviewView
    android:id="@+id/previewView"
    android:layout_width="match_parent"
    android:layout_height="match_parent" />
```

## 3. Request Runtime Camera Permission

Check permission before starting the scanner:

```kotlin
if (!QrPermissions.hasCameraPermission(this)) {
    requestPermissionLauncher.launch(QrPermissions.CAMERA_PERMISSION)
}
```

## 4. Kotlin Usage

```kotlin
val config = QrConfig(
    supportedFormats = setOf(QrFormat.QR_CODE, QrFormat.EAN_13),
    scanMode = QrScanMode.CONTINUOUS,
    cameraFacing = QrCameraFacing.BACK,
    duplicateTimeoutMs = 1_500L,
    enableDuplicateFilter = true,
    enableAutoFocus = true,
    enableTapToFocus = true,
)

val scanner = QrScanner(this, this, previewView, config)
    .setStateListener { state -> /* idle, starting, scanning, stopped, error, released */ }
    .setErrorListener { error -> /* handle QrError */ }

scanner.start { result ->
    // result.content preserves the raw payload
    // result.payload is a sealed QrPayload (Url, Wifi, Email, Phone, Sms, Contact, Geo, CalendarEvent, Text, Unknown)
}
```

## 5. Java Usage

Use `QrConfig.builder()` and lambda listeners (`QrScanListener`, `QrErrorListener`, `QrStateListener`):

```java
QrConfig config = QrConfig.builder()
        .setScanMode(QrScanMode.SINGLE)
        .setDuplicateTimeoutMs(2000L)
        .build();

QrScanner scanner = new QrScanner(this, this, previewView, config);
scanner.start(result -> {
    System.out.println(result.getContent());
});
```

## 6. Offline Gallery Image Scanning (No Camera Permission Required)

Kotlin coroutines:

```kotlin
lifecycleScope.launch {
    val results = QrImageScanner.scanUri(this@MainActivity, imageUri)
}
```

Java callback API:

```java
QrImageScanner.scanUriAsync(this, imageUri, QrConfig.defaults(),
    results -> { /* handle list */ },
    error -> { /* handle QrError */ }
);
```

## 7. Lifecycle Cleanup

`QrScanner` registers as a `DefaultLifecycleObserver` on your `LifecycleOwner` and automatically calls `release()` on `ON_DESTROY`. Calling `scanner.stop()` pauses scanning; calling `scanner.release()` permanently frees camera and analyzer resources.
