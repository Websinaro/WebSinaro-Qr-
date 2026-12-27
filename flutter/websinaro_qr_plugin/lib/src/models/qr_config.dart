import 'qr_format.dart';
import 'qr_scanner_state.dart';

/// Immutable configuration passed to `QrScannerController.start()`.
class QrConfig {
  const QrConfig({
    this.supportedFormats = const <QrFormat>[QrFormat.qrCode],
    this.scanMode = QrScanMode.continuous,
    this.cameraFacing = QrCameraFacing.back,
    this.duplicateTimeoutMs = 1500,
    this.enableDuplicateFilter = true,
    this.enableTorchByDefault = false,
    this.enableAutoFocus = true,
    this.enableTapToFocus = true,
  })  : assert(duplicateTimeoutMs >= 0, 'duplicateTimeoutMs must be >= 0');

  final List<QrFormat> supportedFormats;
  final QrScanMode scanMode;
  final QrCameraFacing cameraFacing;
  final int duplicateTimeoutMs;
  final bool enableDuplicateFilter;
  final bool enableTorchByDefault;
  final bool enableAutoFocus;
  final bool enableTapToFocus;

  Map<String, Object?> toMap() {
    if (supportedFormats.isEmpty) {
      throw ArgumentError.value(
        supportedFormats,
        'supportedFormats',
        'supportedFormats must not be empty',
      );
    }
    return <String, Object?>{
      'supportedFormats':
          supportedFormats.map((f) => f.wireName).toList(growable: false),
      'scanMode': scanMode.wireName,
      'cameraFacing': cameraFacing.wireName,
      'duplicateTimeoutMs': duplicateTimeoutMs,
      'enableDuplicateFilter': enableDuplicateFilter,
      'enableTorchByDefault': enableTorchByDefault,
      'enableAutoFocus': enableAutoFocus,
      'enableTapToFocus': enableTapToFocus,
    };
  }
}
