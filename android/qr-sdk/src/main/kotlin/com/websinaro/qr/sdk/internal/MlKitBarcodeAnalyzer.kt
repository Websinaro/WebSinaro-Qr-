package com.websinaro.qr.sdk.internal

import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.websinaro.qr.core.filter.DuplicateScanFilter
import com.websinaro.qr.core.model.QrConfig
import com.websinaro.qr.core.model.QrError
import com.websinaro.qr.core.model.QrErrorCode
import com.websinaro.qr.core.model.QrResult
import com.websinaro.qr.core.parser.QrPayloadParser
import java.io.Closeable
import java.util.concurrent.atomic.AtomicBoolean

/**
 * CameraX [ImageAnalysis.Analyzer] powered by on-device ML Kit barcode detection.
 *
 * Guarantees safe [ImageProxy] closure on every exit path and applies duplicate filtering
 * plus single-flight processing to avoid frame pileups.
 */
internal class MlKitBarcodeAnalyzer(
    config: QrConfig,
    private val duplicateFilter: DuplicateScanFilter,
    private val onResult: (QrResult) -> Unit,
    private val onError: (QrError) -> Unit,
) : ImageAnalysis.Analyzer, Closeable {

    private val scanner: BarcodeScanner = BarcodeScanning.getClient(
        BarcodeFormatMapper.buildOptions(config.supportedFormats)
    )
    private val isClosed = AtomicBoolean(false)
    private val isProcessing = AtomicBoolean(false)

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        if (isClosed.get()) {
            imageProxy.close()
            return
        }

        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }

        if (!isProcessing.compareAndSet(false, true)) {
            imageProxy.close()
            return
        }

        val inputImage = try {
            InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        } catch (e: Exception) {
            isProcessing.set(false)
            imageProxy.close()
            onError(QrError(QrErrorCode.DETECTION_FAILED, "Failed to prepare camera frame.", e))
            return
        }

        scanner.process(inputImage)
            .addOnSuccessListener { barcodes ->
                if (!isClosed.get()) {
                    handleBarcodes(barcodes)
                }
            }
            .addOnFailureListener { e ->
                if (!isClosed.get()) {
                    onError(
                        QrError(
                            QrErrorCode.DETECTION_FAILED,
                            e.message ?: "Barcode detection failed.",
                            e,
                        )
                    )
                }
            }
            .addOnCompleteListener {
                isProcessing.set(false)
                imageProxy.close()
            }
    }

    private fun handleBarcodes(barcodes: List<Barcode>) {
        for (barcode in barcodes) {
            val rawValue = barcode.rawValue ?: continue
            if (!duplicateFilter.shouldEmit(rawValue)) continue

            val payload = QrPayloadParser.parse(rawValue)
            val result = QrResult(
                rawValue = rawValue,
                format = BarcodeFormatMapper.fromMlKitFormat(barcode.format),
                type = payload.type,
                payload = payload,
                timestampMs = System.currentTimeMillis(),
                isFromImage = false,
            )
            onResult(result)
            break
        }
    }

    override fun close() {
        if (isClosed.compareAndSet(false, true)) {
            try {
                scanner.close()
            } catch (_: Exception) {
                // Safe close on teardown
            }
        }
    }
}
