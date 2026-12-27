import 'package:flutter_test/flutter_test.dart';
import 'package:websinaro_qr_plugin/websinaro_qr_plugin.dart';

void main() {
  group('QrConfig', () {
    test('serializes defaults properly', () {
      const config = QrConfig();
      final map = config.toMap();
      expect(map['supportedFormats'], <String>['qr_code']);
      expect(map['scanMode'], 'continuous');
      expect(map['cameraFacing'], 'back');
      expect(map['duplicateTimeoutMs'], 1500);
      expect(map['enableDuplicateFilter'], isTrue);
      expect(map['enableTorchByDefault'], isFalse);
      expect(map['enableAutoFocus'], isTrue);
      expect(map['enableTapToFocus'], isTrue);
    });

    test('throws when supportedFormats is empty', () {
      const config = QrConfig(supportedFormats: <QrFormat>[]);
      expect(config.toMap, throwsArgumentError);
    });
  });
}
