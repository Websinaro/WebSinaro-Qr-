import 'qr_content_type.dart';
import 'qr_format.dart';
import 'qr_payload.dart';

/// Structured scan result returned by `QrScannerController`.
class QrResult {
  const QrResult({
    required this.rawValue,
    required this.format,
    required this.type,
    required this.payload,
    required this.timestampMs,
    this.isFromImage = false,
  });

  final String rawValue;
  final QrFormat format;
  final QrContentType type;
  final QrPayload payload;
  final int timestampMs;
  final bool isFromImage;

  /// Convenience alias for [rawValue].
  String get content => rawValue;

  factory QrResult.fromMap(Map<Object?, Object?> map) {
    final raw = (map['rawValue'] ?? map['content'] ?? '') as String;
    final rawPayload = map['payload'];
    final payload = rawPayload is Map<Object?, Object?>
        ? QrPayload.fromMap(rawPayload)
        : QrUnknownPayload(raw: raw);

    return QrResult(
      rawValue: raw,
      format: QrFormat.fromWireName(map['format'] as String?),
      type: QrContentType.fromWireName(map['type'] as String?),
      payload: payload,
      timestampMs: (map['timestampMs'] as num?)?.toInt() ??
          DateTime.now().millisecondsSinceEpoch,
      isFromImage: (map['isFromImage'] as bool?) ?? false,
    );
  }
}
