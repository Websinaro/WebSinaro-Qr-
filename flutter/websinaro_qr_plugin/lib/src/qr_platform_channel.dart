import 'package:flutter/services.dart';

/// Shared platform channel and platform-view identifiers matching Android Kotlin constants.
abstract final class QrChannelConstants {
  static const String methodChannelName = 'com.websinaro.qr/methods';
  static const String resultsEventChannelName = 'com.websinaro.qr/results';
  static const String stateEventChannelName = 'com.websinaro.qr/state';
  static const String previewViewType = 'com.websinaro.qr/preview';

  static const MethodChannel methodChannel = MethodChannel(methodChannelName);
  static const EventChannel resultsEventChannel =
      EventChannel(resultsEventChannelName);
  static const EventChannel stateEventChannel =
      EventChannel(stateEventChannelName);
}
