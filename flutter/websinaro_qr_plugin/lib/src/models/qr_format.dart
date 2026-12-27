/// Supported barcode and QR formats matching Android `QrFormat`.
enum QrFormat {
  qrCode('qr_code'),
  aztec('aztec'),
  dataMatrix('data_matrix'),
  pdf417('pdf417'),
  code128('code_128'),
  code39('code_39'),
  code93('code_93'),
  codabar('codabar'),
  ean13('ean_13'),
  ean8('ean_8'),
  itf('itf'),
  upcA('upc_a'),
  upcE('upc_e'),
  unknown('unknown');

  const QrFormat(this.wireName);

  final String wireName;

  static QrFormat fromWireName(String? value) {
    if (value == null) return QrFormat.unknown;
    for (final item in QrFormat.values) {
      if (item.wireName.toLowerCase() == value.toLowerCase()) return item;
    }
    return QrFormat.unknown;
  }
}
