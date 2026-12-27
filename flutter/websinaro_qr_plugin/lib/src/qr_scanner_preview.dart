import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';

import 'qr_platform_channel.dart';

/// Embeds the native CameraX `PreviewView` with zero mandatory overlay UI.
///
/// The consuming application decides the size, framing, masks, and controls
/// rendered above or around this widget.
class QrScannerPreview extends StatelessWidget {
  const QrScannerPreview({super.key, this.onPlatformViewCreated});

  final PlatformViewCreatedCallback? onPlatformViewCreated;

  @override
  Widget build(BuildContext context) {
    if (defaultTargetPlatform == TargetPlatform.android) {
      return AndroidView(
        viewType: QrChannelConstants.previewViewType,
        creationParamsCodec: const StandardMessageCodec(),
        onPlatformViewCreated: onPlatformViewCreated,
      );
    }

    return const Center(
      child: Text('WebSinaro QR preview is currently supported on Android.'),
    );
  }
}
