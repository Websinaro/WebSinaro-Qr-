/// Semantic classification of a scanned QR payload matching Android `QrContentType`.
enum QrContentType {
  url('url'),
  text('text'),
  wifi('wifi'),
  email('email'),
  phone('phone'),
  sms('sms'),
  contact('contact'),
  geo('geo'),
  calendarEvent('calendar_event'),
  unknown('unknown');

  const QrContentType(this.wireName);

  final String wireName;

  static QrContentType fromWireName(String? value) {
    if (value == null) return QrContentType.unknown;
    for (final item in QrContentType.values) {
      if (item.wireName.toLowerCase() == value.toLowerCase()) return item;
    }
    return QrContentType.unknown;
  }
}
