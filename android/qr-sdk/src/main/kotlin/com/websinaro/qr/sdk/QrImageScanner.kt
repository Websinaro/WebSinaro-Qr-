package com.websinaro.qr.sdk

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.websinaro.qr.core.model.QrConfig
import com.websinaro.qr.core.model.QrError
import com.websinaro.qr.core.model.QrErrorCode
import com.websinaro.qr.core.model.QrResult
import com.websinaro.qr.core.model.QrScannerException
import com.websinaro.qr.core.parser.QrPayloadParser
import com.websinaro.qr.sdk.internal.BarcodeFormatMapper
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.io.InputStream
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Offline gallery image scanner that does NOT require camera permission or camera hardware.
 *
 * Security hardening:
 * - Both file-path AND URI decoding enforce [MAX_IMAGE_FILE_BYTES] and [MAX_IMAGE_DIMENSION].
 * - Two-pass `inJustDecodeBounds` + power-of-two `inSampleSize` prevents bitmap OOM/bombs.
 * - Stream decoding uses `AtomicBoolean` single-close ML Kit scanner cleanup and safe recycling.
 * - Error messages never leak raw filesystem paths or content URIs.
 */
object QrImageScanner {

    /** Maximum image file/stream size accepted for local decoding (25 MB). */
    const val MAX_IMAGE_FILE_BYTES: Long = 25L * 1024L * 1024L

    /** Maximum decoded width/height dimension to prevent out-of-memory crashes. */
    const val MAX_IMAGE_DIMENSION: Int = 2048

    /**
     * Suspends and decodes all barcodes found in [uri] with strict size and dimension caps.
     */
    @JvmStatic
    suspend fun scanUri(
        context: Context,
        uri: Uri,
        config: QrConfig = QrConfig.defaults(),
    ): List<QrResult> {
        val bitmap = decodeSafelyFromUri(context, uri)
        return try {
            scanBitmap(bitmap, config)
        } finally {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }

    /**
     * Suspends and decodes all barcodes found in a local image file [path].
     */
    @JvmStatic
    suspend fun scanFilePath(
        path: String,
        config: QrConfig = QrConfig.defaults(),
    ): List<QrResult> {
        val bitmap = decodeSafelyFromFile(path)
        return try {
            scanBitmap(bitmap, config)
        } finally {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }

    /**
     * Suspends and decodes all barcodes found in [bitmap].
     */
    @JvmStatic
    suspend fun scanBitmap(
        bitmap: Bitmap,
        config: QrConfig = QrConfig.defaults(),
    ): List<QrResult> {
        if (bitmap.isRecycled) {
            throw QrScannerException(
                QrError(QrErrorCode.INVALID_IMAGE, "Provided Bitmap has already been recycled.")
            )
        }
        val image = InputImage.fromBitmap(bitmap, 0)
        return processInputImage(image, config)
    }

    /**
     * Java-friendly callback API for scanning a [Uri] without Kotlin coroutines.
     */
    @JvmStatic
    @JvmOverloads
    fun scanUriAsync(
        context: Context,
        uri: Uri,
        config: QrConfig = QrConfig.defaults(),
        onSuccess: (List<QrResult>) -> Unit,
        onError: QrErrorListener,
    ) {
        val bitmap = try {
            decodeSafelyFromUri(context, uri)
        } catch (e: QrScannerException) {
            onError.onError(e.error)
            return
        }
        processInputImageAsync(
            image = InputImage.fromBitmap(bitmap, 0),
            config = config,
            onSuccess = onSuccess,
            onError = onError,
            onComplete = {
                if (!bitmap.isRecycled) {
                    bitmap.recycle()
                }
            },
        )
    }

    /**
     * Java-friendly callback API for scanning a local file path without Kotlin coroutines.
     */
    @JvmStatic
    @JvmOverloads
    fun scanFilePathAsync(
        path: String,
        config: QrConfig = QrConfig.defaults(),
        onSuccess: (List<QrResult>) -> Unit,
        onError: QrErrorListener,
    ) {
        val bitmap = try {
            decodeSafelyFromFile(path)
        } catch (e: QrScannerException) {
            onError.onError(e.error)
            return
        }
        processInputImageAsync(
            image = InputImage.fromBitmap(bitmap, 0),
            config = config,
            onSuccess = onSuccess,
            onError = onError,
            onComplete = {
                if (!bitmap.isRecycled) {
                    bitmap.recycle()
                }
            },
        )
    }

    private fun decodeSafelyFromUri(context: Context, uri: Uri): Bitmap {
        val resolver = context.contentResolver

        // Check declared descriptor size before opening streams when provider exposes it.
        try {
            resolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                val declaredLength = afd.length
                if (declaredLength != AssetFileDescriptor.UNKNOWN_LENGTH &&
                    (declaredLength <= 0L || declaredLength > MAX_IMAGE_FILE_BYTES)
                ) {
                    throw QrScannerException(
                        QrError(
                            QrErrorCode.INVALID_IMAGE,
                            "Image size is outside the safe decoding limit.",
                        )
                    )
                }
            }
        } catch (e: QrScannerException) {
            throw e
        } catch (e: SecurityException) {
            throw QrScannerException(
                QrError(QrErrorCode.PERMISSION_DENIED, "Permission denied reading image URI.", e)
            )
        } catch (_: Exception) {
            // Some content providers do not support AssetFileDescriptor; proceed to stream pass.
        }

        // Pass 1: Read image bounds only (zero pixel allocation).
        val boundsOptions = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        openBoundedStream(context, uri) { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        }
        if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
            throw QrScannerException(
                QrError(QrErrorCode.INVALID_IMAGE, "Unsupported or corrupted image format.")
            )
        }

        // Pass 2: Decode downsampled bitmap within MAX_IMAGE_DIMENSION.
        val sampleSize = calculateInSampleSize(
            width = boundsOptions.outWidth,
            height = boundsOptions.outHeight,
            maxDimension = MAX_IMAGE_DIMENSION,
        )
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }

        return try {
            openBoundedStream(context, uri) { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: throw QrScannerException(
                QrError(QrErrorCode.INVALID_IMAGE, "Unsupported or corrupted image format.")
            )
        } catch (e: QrScannerException) {
            throw e
        } catch (e: OutOfMemoryError) {
            throw QrScannerException(
                QrError(QrErrorCode.INVALID_IMAGE, "Image is too large to decode safely.", e)
            )
        }
    }

    private fun <T> openBoundedStream(
        context: Context,
        uri: Uri,
        block: (InputStream) -> T,
    ): T {
        val rawStream = try {
            context.contentResolver.openInputStream(uri)
        } catch (e: SecurityException) {
            throw QrScannerException(
                QrError(QrErrorCode.PERMISSION_DENIED, "Permission denied reading image URI.", e)
            )
        } catch (e: Exception) {
            throw QrScannerException(
                QrError(QrErrorCode.INVALID_IMAGE, "Unable to open image stream.", e)
            )
        } ?: throw QrScannerException(
            QrError(QrErrorCode.INVALID_IMAGE, "Unable to open image stream.")
        )

        return rawStream.use { stream ->
            block(BoundedInputStream(stream, MAX_IMAGE_FILE_BYTES))
        }
    }

    private fun decodeSafelyFromFile(path: String): Bitmap {
        val file = File(path)
        if (!file.exists() || !file.isFile) {
            throw QrScannerException(
                QrError(QrErrorCode.INVALID_IMAGE, "Image file does not exist.")
            )
        }
        if (file.length() <= 0L || file.length() > MAX_IMAGE_FILE_BYTES) {
            throw QrScannerException(
                QrError(
                    QrErrorCode.INVALID_IMAGE,
                    "Image file size is outside the safe decoding limit.",
                )
            )
        }

        val boundsOptions = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeFile(file.absolutePath, boundsOptions)
        if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
            throw QrScannerException(
                QrError(QrErrorCode.INVALID_IMAGE, "Unsupported or corrupted image file.")
            )
        }

        val sampleSize = calculateInSampleSize(
            width = boundsOptions.outWidth,
            height = boundsOptions.outHeight,
            maxDimension = MAX_IMAGE_DIMENSION,
        )
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }

        return try {
            BitmapFactory.decodeFile(file.absolutePath, decodeOptions)
                ?: throw QrScannerException(
                    QrError(QrErrorCode.INVALID_IMAGE, "Unsupported or corrupted image file.")
                )
        } catch (e: OutOfMemoryError) {
            throw QrScannerException(
                QrError(QrErrorCode.INVALID_IMAGE, "Image is too large to decode safely.", e)
            )
        }
    }

    internal fun calculateInSampleSize(width: Int, height: Int, maxDimension: Int): Int {
        var inSampleSize = 1
        var halfWidth = width
        var halfHeight = height
        while (halfWidth > maxDimension || halfHeight > maxDimension) {
            inSampleSize *= 2
            halfWidth /= 2
            halfHeight /= 2
        }
        return inSampleSize
    }

    private class BoundedInputStream(
        private val delegate: InputStream,
        private val maxBytes: Long,
    ) : InputStream() {
        private var bytesRead: Long = 0L

        override fun read(): Int {
            val value = delegate.read()
            if (value != -1) {
                bytesRead += 1L
                ensureWithinLimit()
            }
            return value
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            val count = delegate.read(b, off, len)
            if (count > 0) {
                bytesRead += count.toLong()
                ensureWithinLimit()
            }
            return count
        }

        override fun close() {
            delegate.close()
        }

        private fun ensureWithinLimit() {
            if (bytesRead > maxBytes) {
                throw QrScannerException(
                    QrError(
                        QrErrorCode.INVALID_IMAGE,
                        "Image stream exceeded the safe decoding limit.",
                    )
                )
            }
        }
    }

    private suspend fun processInputImage(
        image: InputImage,
        config: QrConfig,
    ): List<QrResult> = suspendCancellableCoroutine { continuation ->
        val scanner = BarcodeScanning.getClient(
            BarcodeFormatMapper.buildOptions(config.supportedFormats)
        )
        val closed = AtomicBoolean(false)
        val closeOnce = {
            if (closed.compareAndSet(false, true)) {
                try {
                    scanner.close()
                } catch (_: Exception) {
                }
            }
        }

        continuation.invokeOnCancellation { closeOnce() }

        scanner.process(image)
            .addOnSuccessListener { barcodes ->
                val results = barcodes.mapNotNull { barcode ->
                    val raw = barcode.rawValue ?: return@mapNotNull null
                    val payload = QrPayloadParser.parse(raw)
                    QrResult(
                        rawValue = raw,
                        format = BarcodeFormatMapper.fromMlKitFormat(barcode.format),
                        type = payload.type,
                        payload = payload,
                        timestampMs = System.currentTimeMillis(),
                        isFromImage = true,
                    )
                }
                if (continuation.isActive) {
                    continuation.resume(results)
                }
            }
            .addOnFailureListener { e ->
                if (continuation.isActive) {
                    continuation.resumeWithException(
                        QrScannerException(
                            QrError(
                                QrErrorCode.DETECTION_FAILED,
                                e.message ?: "Failed to scan image for barcodes.",
                                e,
                            )
                        )
                    )
                }
            }
            .addOnCompleteListener { closeOnce() }
    }

    private fun processInputImageAsync(
        image: InputImage,
        config: QrConfig,
        onSuccess: (List<QrResult>) -> Unit,
        onError: QrErrorListener,
        onComplete: (() -> Unit)? = null,
    ) {
        val scanner = BarcodeScanning.getClient(
            BarcodeFormatMapper.buildOptions(config.supportedFormats)
        )
        val closed = AtomicBoolean(false)
        val closeOnce = {
            if (closed.compareAndSet(false, true)) {
                try {
                    scanner.close()
                } catch (_: Exception) {
                }
            }
        }

        scanner.process(image)
            .addOnSuccessListener { barcodes ->
                val results = barcodes.mapNotNull { barcode ->
                    val raw = barcode.rawValue ?: return@mapNotNull null
                    val payload = QrPayloadParser.parse(raw)
                    QrResult(
                        rawValue = raw,
                        format = BarcodeFormatMapper.fromMlKitFormat(barcode.format),
                        type = payload.type,
                        payload = payload,
                        timestampMs = System.currentTimeMillis(),
                        isFromImage = true,
                    )
                }
                onSuccess(results)
            }
            .addOnFailureListener { e ->
                onError.onError(
                    QrError(
                        QrErrorCode.DETECTION_FAILED,
                        e.message ?: "Failed to scan image for barcodes.",
                        e,
                    )
                )
            }
            .addOnCompleteListener {
                closeOnce()
                onComplete?.invoke()
            }
    }
}
