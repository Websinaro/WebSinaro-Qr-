/// Scanning behavior after a QR code is detected.
enum QrScanMode {
  continuous('continuous'),
  single('single');

  const QrScanMode(this.wireName);
  final String wireName;

  static QrScanMode fromWireName(String? value) {
    if (value == 'single') return QrScanMode.single;
    return QrScanMode.continuous;
  }
}

/// Camera lens facing direction.
enum QrCameraFacing {
  back('back'),
  front('front');

  const QrCameraFacing(this.wireName);
  final String wireName;

  static QrCameraFacing fromWireName(String? value) {
    if (value == 'front') return QrCameraFacing.front;
    return QrCameraFacing.back;
  }
}

/// Lifecycle state of the native scanner engine.
enum QrScannerState {
  idle('idle'),
  starting('starting'),
  scanning('scanning'),
  stopped('stopped'),
  error('error'),
  released('released');

  const QrScannerState(this.wireName);
  final String wireName;

  static QrScannerState fromWireName(String? value) {
    if (value == null) return QrScannerState.idle;
    for (final item in QrScannerState.values) {
      if (item.wireName.toLowerCase() == value.toLowerCase()) return item;
    }
    return QrScannerState.idle;
  }
}
