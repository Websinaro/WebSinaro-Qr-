import 'dart:async';

import 'package:flutter/services.dart';

import 'models/qr_config.dart';
import 'models/qr_error.dart';
import 'models/qr_result.dart';
import 'models/qr_scanner_state.dart';
import 'qr_platform_channel.dart';

/// Headless Flutter controller for WebSinaro QR Plugin.
///
/// The consuming app provides its own UI and places [QrScannerPreview] wherever
/// the live camera feed should render.
class QrScannerController {
  QrScannerController({
    MethodChannel? methodChannel,
    EventChannel? resultsEventChannel,
    EventChannel? stateEventChannel,
  })  : _methodChannel = methodChannel ?? QrChannelConstants.methodChannel,
        _resultsEventChannel =
            resultsEventChannel ?? QrChannelConstants.resultsEventChannel,
        _stateEventChannel =
            stateEventChannel ?? QrChannelConstants.stateEventChannel {
    _resultsStream = _resultsEventChannel
        .receiveBroadcastStream()
        .where((event) => event is Map<Object?, Object?>)
        .map((event) => QrResult.fromMap(event as Map<Object?, Object?>))
        .handleError((Object error, StackTrace stackTrace) {
      if (error is PlatformException) {
        throw QrError(
          code: QrErrorCode.fromWireName(error.code),
          message: error.message ?? 'Scanner stream error',
        );
      }
      throw error;
    }).asBroadcastStream();

    _stateStream = _stateEventChannel
        .receiveBroadcastStream()
        .where((event) => event is String)
        .map((event) => QrScannerState.fromWireName(event as String))
        .asBroadcastStream();
  }

  final MethodChannel _methodChannel;
  final EventChannel _resultsEventChannel;
  final EventChannel _stateEventChannel;

  late final Stream<QrResult> _resultsStream;
  late final Stream<QrScannerState> _stateStream;

  bool _disposed = false;
  bool _torchEnabled = false;
  QrCameraFacing _cameraFacing = QrCameraFacing.back;

  /// Broadcast stream of detected QR/barcode results.
  Stream<QrResult> get results => _resultsStream;

  /// Broadcast stream of native scanner lifecycle states.
  Stream<QrScannerState> get states => _stateStream;

  /// Whether torch/flash is currently toggled on.
  bool get isTorchEnabled => _torchEnabled;

  /// Current active camera facing direction.
  QrCameraFacing get cameraFacing => _cameraFacing;

  /// Whether [dispose] has been called on this controller.
  bool get isDisposed => _disposed;

  /// Checks whether camera permission is currently granted.
  Future<bool> hasCameraPermission() async {
    _ensureNotDisposed();
    final granted = await _invoke<bool>('hasCameraPermission');
    return granted ?? false;
  }

  /// Requests runtime camera permission from the OS.
  Future<bool> requestCameraPermission() async {
    _ensureNotDisposed();
    final granted = await _invoke<bool>('requestCameraPermission');
    return granted ?? false;
  }

  /// Starts real-time QR scanning using optional [config].
  Future<void> start({QrConfig config = const QrConfig()}) async {
    _ensureNotDisposed();
    _cameraFacing = config.cameraFacing;
    _torchEnabled = config.enableTorchByDefault;
    await _invoke<void>('start', config.toMap());
  }

  /// Stops active scanning without permanently disposing the controller.
  Future<void> stop() async {
    _ensureNotDisposed();
    _torchEnabled = false;
    await _invoke<void>('stop');
  }

  /// Enables or disables the camera torch/flash.
  Future<void> setTorch(bool enabled) async {
    _ensureNotDisposed();
    await _invoke<void>('setTorch', <String, Object?>{'enabled': enabled});
    _torchEnabled = enabled;
  }

  /// Switches between back and front cameras.
  Future<void> switchCamera() async {
    _ensureNotDisposed();
    final newFacing = await _invoke<String>('switchCamera');
    if (newFacing != null) {
      _cameraFacing = QrCameraFacing.fromWireName(newFacing);
    } else {
      _cameraFacing = _cameraFacing == QrCameraFacing.back
          ? QrCameraFacing.front
          : QrCameraFacing.back;
    }
    _torchEnabled = false;
  }

  /// Clears the duplicate suppression cache.
  Future<void> resetDuplicateFilter() async {
    _ensureNotDisposed();
    await _invoke<void>('resetDuplicateFilter');
  }

  /// Scans an image file path offline without requiring camera access.
  Future<List<QrResult>> scanImagePath(
    String path, {
    QrConfig config = const QrConfig(),
  }) async {
    _ensureNotDisposed();
    if (path.trim().isEmpty) {
      throw const QrError(
        code: QrErrorCode.invalidImage,
        message: 'Image path must not be blank.',
      );
    }
    final rawList = await _invoke<List<Object?>>(
      'scanImagePath',
      <String, Object?>{
        'path': path,
        'config': config.toMap(),
      },
    );
    if (rawList == null) return const <QrResult>[];
    return rawList
        .whereType<Map<Object?, Object?>>()
        .map(QrResult.fromMap)
        .toList(growable: false);
  }

  /// Permanently releases native camera and analyzer resources.
  Future<void> dispose() async {
    if (_disposed) return;
    _disposed = true;
    _torchEnabled = false;
    try {
      await _methodChannel.invokeMethod<void>('release');
    } on PlatformException {
      // Ignore release errors when host engine is detaching.
    } on MissingPluginException {
      // Ignore when tearing down in headless test environments.
    }
  }

  Future<T?> _invoke<T>(String method, [Object? arguments]) async {
    try {
      return await _methodChannel.invokeMethod<T>(method, arguments);
    } on PlatformException catch (e) {
      throw QrError(
        code: QrErrorCode.fromWireName(e.code),
        message: e.message ?? 'Platform channel error on $method',
      );
    }
  }

  void _ensureNotDisposed() {
    if (_disposed) {
      throw const QrError(
        code: QrErrorCode.scannerReleased,
        message: 'QrScannerController has already been disposed.',
      );
    }
  }
}
