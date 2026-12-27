import 'dart:async';

// ignore: deprecated_member_use
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:websinaro_qr_plugin/websinaro_qr_plugin.dart';

void main() {
  runApp(const WebSinaroQrExampleApp());
}

class WebSinaroQrExampleApp extends StatelessWidget {
  const WebSinaroQrExampleApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'WebSinaro QR Demo',
      theme: ThemeData.dark(useMaterial3: true).copyWith(
        colorScheme: ColorScheme.fromSeed(
          seedColor: const Color(0xFF38BDF8),
          brightness: Brightness.dark,
        ),
      ),
      home: const ScannerDemoPage(),
    );
  }
}

class ScannerDemoPage extends StatefulWidget {
  const ScannerDemoPage({super.key});

  @override
  State<ScannerDemoPage> createState() => _ScannerDemoPageState();
}

class _ScannerDemoPageState extends State<ScannerDemoPage> {
  final QrScannerController _controller = QrScannerController();
  StreamSubscription<QrResult>? _resultSub;
  StreamSubscription<QrScannerState>? _stateSub;

  QrResult? _lastResult;
  QrScannerState _state = QrScannerState.idle;
  bool _torchOn = false;
  String? _errorMessage;

  @override
  void initState() {
    super.initState();
    _resultSub = _controller.results.listen(
      (result) {
        if (!mounted) return;
        setState(() {
          _lastResult = result;
          _errorMessage = null;
        });
      },
      onError: (Object error) {
        if (!mounted) return;
        setState(() {
          _errorMessage = error.toString();
        });
      },
    );

    _stateSub = _controller.states.listen((state) {
      if (!mounted) return;
      setState(() => _state = state);
    });
  }

  Future<void> _startScanner() async {
    try {
      var granted = await _controller.hasCameraPermission();
      if (!granted) {
        granted = await _controller.requestCameraPermission();
      }
      if (!granted) {
        setState(() => _errorMessage = 'Camera permission denied.');
        return;
      }
      await _controller.start(
        config: const QrConfig(
          scanMode: QrScanMode.continuous,
          duplicateTimeoutMs: 1500,
        ),
      );
      setState(() => _errorMessage = null);
    } on QrError catch (e) {
      setState(() => _errorMessage = e.toString());
    }
  }

  Future<void> _stopScanner() async {
    try {
      await _controller.stop();
      setState(() => _torchOn = false);
    } on QrError catch (e) {
      setState(() => _errorMessage = e.toString());
    }
  }

  Future<void> _toggleTorch() async {
    final next = !_torchOn;
    try {
      await _controller.setTorch(next);
      setState(() {
        _torchOn = next;
        _errorMessage = null;
      });
    } on QrError catch (e) {
      setState(() => _errorMessage = e.toString());
    }
  }

  Future<void> _switchCamera() async {
    try {
      await _controller.switchCamera();
      setState(() {
        _torchOn = false;
        _errorMessage = null;
      });
    } on QrError catch (e) {
      setState(() => _errorMessage = e.toString());
    }
  }

  Future<void> _copyResult() async {
    final content = _lastResult?.content;
    if (content == null) return;
    await Clipboard.setData(ClipboardData(text: content));
    if (!mounted) return;
    ScaffoldMessenger.of(context).showSnackBar(
      const SnackBar(content: Text('Result copied to clipboard')),
    );
  }

  @override
  void dispose() {
    _resultSub?.cancel();
    _stateSub?.cancel();
    _controller.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final result = _lastResult;
    return Scaffold(
      appBar: AppBar(title: const Text('WebSinaro QR Demo')),
      body: Column(
        children: [
          Expanded(
            child: Stack(
              children: [
                const Positioned.fill(child: QrScannerPreview()),
                Positioned(
                  top: 12,
                  left: 0,
                  right: 0,
                  child: Center(
                    child: DecoratedBox(
                      decoration: BoxDecoration(
                        color: Colors.black54,
                        borderRadius: BorderRadius.circular(16),
                      ),
                      child: Padding(
                        padding: const EdgeInsets.symmetric(
                          horizontal: 12,
                          vertical: 6,
                        ),
                        child: Text('State: ${_state.wireName}'),
                      ),
                    ),
                  ),
                ),
                const Positioned(
                  bottom: 12,
                  right: 12,
                  child: WebSinaroWatermark(),
                ),
              ],
            ),
          ),
          Container(
            width: double.infinity,
            padding: const EdgeInsets.all(16),
            color: const Color(0xFF1F2937),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  result == null
                      ? 'READY'
                      : '${result.type.wireName.toUpperCase()} · ${result.format.wireName.toUpperCase()}',
                  style: const TextStyle(
                    color: Color(0xFF38BDF8),
                    fontWeight: FontWeight.bold,
                    fontSize: 12,
                  ),
                ),
                const SizedBox(height: 4),
                Text(
                  result?.content ?? 'Tap Start to begin scanning.',
                  maxLines: 3,
                  overflow: TextOverflow.ellipsis,
                ),
                if (_errorMessage != null) ...[
                  const SizedBox(height: 6),
                  Text(
                    _errorMessage!,
                    style: const TextStyle(color: Colors.redAccent),
                  ),
                ],
                const SizedBox(height: 8),
                ElevatedButton.icon(
                  onPressed: result == null ? null : _copyResult,
                  icon: const Icon(Icons.copy, size: 16),
                  label: const Text('Copy Result'),
                ),
                const SizedBox(height: 12),
                Row(
                  children: [
                    Expanded(
                      child: ElevatedButton(
                        onPressed: _startScanner,
                        child: const Text('Start'),
                      ),
                    ),
                    const SizedBox(width: 8),
                    Expanded(
                      child: OutlinedButton(
                        onPressed: _stopScanner,
                        child: const Text('Stop'),
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 8),
                Row(
                  children: [
                    Expanded(
                      child: OutlinedButton(
                        onPressed: _toggleTorch,
                        child: Text(_torchOn ? 'Torch Off' : 'Torch On'),
                      ),
                    ),
                    const SizedBox(width: 8),
                    Expanded(
                      child: OutlinedButton(
                        onPressed: _switchCamera,
                        child: const Text('Switch Camera'),
                      ),
                    ),
                  ],
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}
