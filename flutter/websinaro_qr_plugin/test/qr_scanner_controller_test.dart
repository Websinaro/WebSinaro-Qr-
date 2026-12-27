import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:websinaro_qr_plugin/websinaro_qr_plugin.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();

  const methodChannel = MethodChannel(QrChannelConstants.methodChannelName);
  final calls = <MethodCall>[];

  setUp(() {
    calls.clear();
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(methodChannel, (MethodCall call) async {
      calls.add(call);
      switch (call.method) {
        case 'hasCameraPermission':
          return true;
        case 'requestCameraPermission':
          return true;
        case 'switchCamera':
          return 'front';
        case 'scanImagePath':
          return <Map<String, Object?>>[
            <String, Object?>{
              'rawValue': 'https://websinaro.com/img',
              'content': 'https://websinaro.com/img',
              'format': 'qr_code',
              'type': 'url',
              'timestampMs': 1700000000000,
              'isFromImage': true,
              'payload': <String, Object?>{
                'type': 'url',
                'url': 'https://websinaro.com/img',
                'scheme': 'https',
                'host': 'websinaro.com',
              },
            },
          ];
        default:
          return null;
      }
    });
  });

  tearDown(() {
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(methodChannel, null);
  });

  test('dispatches start, torch, switch, stop, and dispose methods', () async {
    final controller = QrScannerController();

    expect(await controller.hasCameraPermission(), isTrue);
    await controller.start(config: const QrConfig(scanMode: QrScanMode.single));
    await controller.setTorch(true);
    expect(controller.isTorchEnabled, isTrue);

    await controller.switchCamera();
    expect(controller.cameraFacing, QrCameraFacing.front);
    expect(controller.isTorchEnabled, isFalse);

    final imageResults = await controller.scanImagePath('/tmp/sample.png');
    expect(imageResults.length, 1);
    expect(imageResults.first.content, 'https://websinaro.com/img');
    expect(imageResults.first.isFromImage, isTrue);

    await controller.stop();
    await controller.dispose();
    expect(controller.isDisposed, isTrue);

    expect(
      calls.map((c) => c.method).toList(),
      <String>[
        'hasCameraPermission',
        'start',
        'setTorch',
        'switchCamera',
        'scanImagePath',
        'stop',
        'release',
      ],
    );
  });

  test('rejects blank image path before invoking platform channel', () async {
    final controller = QrScannerController();
    expect(
      () => controller.scanImagePath('   '),
      throwsA(
        isA<QrError>()
            .having((e) => e.code, 'code', QrErrorCode.invalidImage),
      ),
    );
    expect(calls, isEmpty);
  });

  test('masks Wi-Fi password in QrWifiPayload.toString()', () {
    const wifi = QrWifiPayload(
      ssid: 'CorpNet',
      password: 'TopSecretPassword',
      encryption: 'WPA',
    );
    expect(wifi.toString(), isNot(contains('TopSecretPassword')));
    expect(wifi.toString(), contains('***'));
  });

  test('throws QrError with scannerReleased after dispose', () async {
    final controller = QrScannerController();
    await controller.dispose();

    expect(
      controller.start,
      throwsA(
        isA<QrError>()
            .having((e) => e.code, 'code', QrErrorCode.scannerReleased),
      ),
    );
  });

  test('propagates PlatformException as QrError', () async {
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(methodChannel, (MethodCall call) async {
      throw PlatformException(
        code: 'permission_denied',
        message: 'Camera permission required',
      );
    });

    final controller = QrScannerController();
    expect(
      controller.start,
      throwsA(
        isA<QrError>()
            .having((e) => e.code, 'code', QrErrorCode.permissionDenied),
      ),
    );
  });
}
