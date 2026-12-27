/// Machine-readable error codes matching Android `QrErrorCode`.
enum QrErrorCode {
  permissionDenied('permission_denied'),
  cameraUnavailable('camera_unavailable'),
  cameraStartFailed('camera_start_failed'),
  torchUnavailable('torch_unavailable'),
  sessionAlreadyActive('session_already_active'),
  scannerReleased('scanner_released'),
  invalidImage('invalid_image'),
  detectionFailed('detection_failed'),
  invalidConfig('invalid_config'),
  unknown('unknown');

  const QrErrorCode(this.wireName);
  final String wireName;

  static QrErrorCode fromWireName(String? value) {
    if (value == null) return QrErrorCode.unknown;
    for (final item in QrErrorCode.values) {
      if (item.wireName.toLowerCase() == value.toLowerCase()) return item;
    }
    return QrErrorCode.unknown;
  }
}

/// Structured scanner exception raised over platform channels.
class QrError implements Exception {
  const QrError({required this.code, required this.message});

  final QrErrorCode code;
  final String message;

  factory QrError.fromMap(Map<Object?, Object?> map) {
    return QrError(
      code: QrErrorCode.fromWireName(map['code'] as String?),
      message: (map['message'] as String?) ?? 'Unknown scanner error',
    );
  }

  @override
  String toString() => 'QrError(${code.wireName}): $message';
}
