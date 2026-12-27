import 'package:flutter_test/flutter_test.dart';
import 'package:websinaro_qr_plugin/websinaro_qr_plugin.dart';

void main() {
  group('QrResult.fromMap', () {
    test('deserializes URL payload', () {
      final result = QrResult.fromMap(<Object?, Object?>{
        'rawValue': 'https://websinaro.com',
        'content': 'https://websinaro.com',
        'format': 'qr_code',
        'type': 'url',
        'timestampMs': 1700000000000,
        'isFromImage': false,
        'payload': <Object?, Object?>{
          'type': 'url',
          'url': 'https://websinaro.com',
          'scheme': 'https',
          'host': 'websinaro.com',
        },
      });

      expect(result.content, 'https://websinaro.com');
      expect(result.format, QrFormat.qrCode);
      expect(result.type, QrContentType.url);
      expect(result.payload, isA<QrUrlPayload>());
      final url = result.payload as QrUrlPayload;
      expect(url.host, 'websinaro.com');
      expect(url.scheme, 'https');
      expect(result.isFromImage, isFalse);
    });

    test('deserializes Wi-Fi payload', () {
      final result = QrResult.fromMap(<Object?, Object?>{
        'rawValue': 'WIFI:T:WPA;S:Office;P:pass123;;',
        'format': 'qr_code',
        'type': 'wifi',
        'timestampMs': 1700000000001,
        'isFromImage': true,
        'payload': <Object?, Object?>{
          'type': 'wifi',
          'ssid': 'Office',
          'password': 'pass123',
          'encryption': 'WPA',
          'isHidden': false,
        },
      });

      expect(result.isFromImage, isTrue);
      expect(result.payload, isA<QrWifiPayload>());
      final wifi = result.payload as QrWifiPayload;
      expect(wifi.ssid, 'Office');
      expect(wifi.encryption, 'WPA');
    });

    test('deserializes Contact payload', () {
      final result = QrResult.fromMap(<Object?, Object?>{
        'rawValue': 'BEGIN:VCARD...',
        'format': 'qr_code',
        'type': 'contact',
        'timestampMs': 1700000000002,
        'payload': <Object?, Object?>{
          'type': 'contact',
          'fullName': 'Jane Doe',
          'phones': <String>['+919876543210'],
          'emails': <String>['jane@websinaro.com'],
        },
      });

      final contact = result.payload as QrContactPayload;
      expect(contact.fullName, 'Jane Doe');
      expect(contact.phones, <String>['+919876543210']);
      expect(contact.emails, <String>['jane@websinaro.com']);
    });
  });
}
