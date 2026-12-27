import 'qr_content_type.dart';

/// Structured representation of a parsed QR payload.
sealed class QrPayload {
  const QrPayload();

  QrContentType get type;

  factory QrPayload.fromMap(Map<Object?, Object?> map) {
    final type = QrContentType.fromWireName(map['type'] as String?);
    switch (type) {
      case QrContentType.url:
        return QrUrlPayload(
          url: (map['url'] as String?) ?? '',
          scheme: map['scheme'] as String?,
          host: map['host'] as String?,
        );
      case QrContentType.text:
        return QrTextPayload(text: (map['text'] as String?) ?? '');
      case QrContentType.wifi:
        return QrWifiPayload(
          ssid: (map['ssid'] as String?) ?? '',
          password: map['password'] as String?,
          encryption: (map['encryption'] as String?) ?? 'nopass',
          isHidden: (map['isHidden'] as bool?) ?? false,
        );
      case QrContentType.email:
        return QrEmailPayload(
          address: (map['address'] as String?) ?? '',
          subject: map['subject'] as String?,
          body: map['body'] as String?,
          cc: map['cc'] as String?,
        );
      case QrContentType.phone:
        return QrPhonePayload(number: (map['number'] as String?) ?? '');
      case QrContentType.sms:
        return QrSmsPayload(
          number: (map['number'] as String?) ?? '',
          message: map['message'] as String?,
        );
      case QrContentType.contact:
        return QrContactPayload(
          fullName: map['fullName'] as String?,
          organization: map['organization'] as String?,
          title: map['title'] as String?,
          phones: _stringList(map['phones']),
          emails: _stringList(map['emails']),
          urls: _stringList(map['urls']),
          address: map['address'] as String?,
          note: map['note'] as String?,
        );
      case QrContentType.geo:
        final lat = (map['latitude'] as num?)?.toDouble() ?? 0.0;
        final lon = (map['longitude'] as num?)?.toDouble() ?? 0.0;
        final alt = (map['altitude'] as num?)?.toDouble();
        return QrGeoPayload(
          latitude: lat.isFinite ? lat : 0.0,
          longitude: lon.isFinite ? lon : 0.0,
          altitude: (alt != null && alt.isFinite) ? alt : null,
          query: map['query'] as String?,
        );
      case QrContentType.calendarEvent:
        return QrCalendarEventPayload(
          summary: map['summary'] as String?,
          description: map['description'] as String?,
          location: map['location'] as String?,
          start: map['start'] as String?,
          end: map['end'] as String?,
          organizer: map['organizer'] as String?,
        );
      case QrContentType.unknown:
        return QrUnknownPayload(raw: (map['raw'] as String?) ?? '');
    }
  }

  static List<String> _stringList(Object? raw) {
    if (raw is List) {
      return raw.whereType<String>().toList(growable: false);
    }
    return const <String>[];
  }
}

final class QrUrlPayload extends QrPayload {
  const QrUrlPayload({required this.url, this.scheme, this.host});
  final String url;
  final String? scheme;
  final String? host;

  @override
  QrContentType get type => QrContentType.url;
}

final class QrTextPayload extends QrPayload {
  const QrTextPayload({required this.text});
  final String text;

  @override
  QrContentType get type => QrContentType.text;
}

final class QrWifiPayload extends QrPayload {
  const QrWifiPayload({
    required this.ssid,
    this.password,
    required this.encryption,
    this.isHidden = false,
  });
  final String ssid;
  final String? password;
  final String encryption;
  final bool isHidden;

  @override
  QrContentType get type => QrContentType.wifi;

  /// Masks [password] to avoid accidental credential leaks in logs or crash reports.
  @override
  String toString() =>
      "QrWifiPayload(ssid='$ssid', password=${password != null ? '***' : 'null'}, encryption='$encryption', isHidden=$isHidden)";
}

final class QrEmailPayload extends QrPayload {
  const QrEmailPayload({
    required this.address,
    this.subject,
    this.body,
    this.cc,
  });
  final String address;
  final String? subject;
  final String? body;
  final String? cc;

  @override
  QrContentType get type => QrContentType.email;
}

final class QrPhonePayload extends QrPayload {
  const QrPhonePayload({required this.number});
  final String number;

  @override
  QrContentType get type => QrContentType.phone;
}

final class QrSmsPayload extends QrPayload {
  const QrSmsPayload({required this.number, this.message});
  final String number;
  final String? message;

  @override
  QrContentType get type => QrContentType.sms;
}

final class QrContactPayload extends QrPayload {
  const QrContactPayload({
    this.fullName,
    this.organization,
    this.title,
    this.phones = const <String>[],
    this.emails = const <String>[],
    this.urls = const <String>[],
    this.address,
    this.note,
  });
  final String? fullName;
  final String? organization;
  final String? title;
  final List<String> phones;
  final List<String> emails;
  final List<String> urls;
  final String? address;
  final String? note;

  @override
  QrContentType get type => QrContentType.contact;
}

final class QrGeoPayload extends QrPayload {
  const QrGeoPayload({
    required this.latitude,
    required this.longitude,
    this.altitude,
    this.query,
  });
  final double latitude;
  final double longitude;
  final double? altitude;
  final String? query;

  @override
  QrContentType get type => QrContentType.geo;
}

final class QrCalendarEventPayload extends QrPayload {
  const QrCalendarEventPayload({
    this.summary,
    this.description,
    this.location,
    this.start,
    this.end,
    this.organizer,
  });
  final String? summary;
  final String? description;
  final String? location;
  final String? start;
  final String? end;
  final String? organizer;

  @override
  QrContentType get type => QrContentType.calendarEvent;
}

final class QrUnknownPayload extends QrPayload {
  const QrUnknownPayload({required this.raw});
  final String raw;

  @override
  QrContentType get type => QrContentType.unknown;
}
