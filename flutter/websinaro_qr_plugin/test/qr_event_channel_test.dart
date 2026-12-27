import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:websinaro_qr_plugin/websinaro_qr_plugin.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();

  const codec = StandardMethodCodec();
  const resultsChannel = QrChannelConstants.resultsEventChannelName;
  const stateChannel = QrChannelConstants.stateEventChannelName;

  setUp(() {
    final messenger =
        TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger;

    messenger.setMockMessageHandler(resultsChannel, (ByteData? message) async {
      final call = codec.decodeMethodCall(message);
      if (call.method == 'listen' || call.method == 'cancel') {
        return codec.encodeSuccessEnvelope(null);
      }
      return null;
    });

    messenger.setMockMessageHandler(stateChannel, (ByteData? message) async {
      final call = codec.decodeMethodCall(message);
      if (call.method == 'listen' || call.method == 'cancel') {
        return codec.encodeSuccessEnvelope(null);
      }
      return null;
    });
  });

  tearDown(() {
    final messenger =
        TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger;
    messenger.setMockMessageHandler(resultsChannel, null);
    messenger.setMockMessageHandler(stateChannel, null);
  });

  test('streams decoded QrResult events from EventChannel', () async {
    final controller = QrScannerController();
    final futureResult = controller.results.first;

    final encoded = codec.encodeSuccessEnvelope(<String, Object?>{
      'rawValue': 'tel:+919876543210',
      'content': 'tel:+919876543210',
      'format': 'qr_code',
      'type': 'phone',
      'timestampMs': 1700000000000,
      'isFromImage': false,
      'payload': <String, Object?>{
        'type': 'phone',
        'number': '+919876543210',
      },
    });

    await TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .handlePlatformMessage(resultsChannel, encoded, (_) {});

    final result = await futureResult;
    expect(result.type, QrContentType.phone);
    expect(result.payload, isA<QrPhonePayload>());
    expect((result.payload as QrPhonePayload).number, '+919876543210');
  });

  test('streams QrScannerState transitions from state EventChannel', () async {
    final controller = QrScannerController();
    final futureState = controller.states.first;

    final encoded = codec.encodeSuccessEnvelope('scanning');
    await TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .handlePlatformMessage(stateChannel, encoded, (_) {});

    expect(await futureState, QrScannerState.scanning);
  });
}
