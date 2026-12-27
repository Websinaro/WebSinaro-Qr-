import 'package:flutter/widgets.dart';

/// Optional, lightweight watermark badge ("Powered by WebSinaro").
///
/// The scanner itself remains headless; apps may place this widget over
/// `QrScannerPreview` if they wish to display WebSinaro attribution.
class WebSinaroWatermark extends StatelessWidget {
  const WebSinaroWatermark({
    super.key,
    this.text = 'Powered by WebSinaro',
    this.opacity = 0.72,
  });

  final String text;
  final double opacity;

  @override
  Widget build(BuildContext context) {
    return IgnorePointer(
      child: Opacity(
        opacity: opacity.clamp(0.0, 1.0),
        child: DecoratedBox(
          decoration: BoxDecoration(
            color: const Color(0x8A000000),
            borderRadius: BorderRadius.circular(12),
          ),
          child: Padding(
            padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
            child: Text(
              text,
              style: const TextStyle(
                color: Color(0xFFFFFFFF),
                fontSize: 11,
                fontWeight: FontWeight.w600,
                letterSpacing: 0.3,
              ),
            ),
          ),
        ),
      ),
    );
  }
}
