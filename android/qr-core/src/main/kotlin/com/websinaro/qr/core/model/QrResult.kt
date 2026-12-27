package com.websinaro.qr.core.model

/**
 * Structured result emitted for each detected QR code or barcode.
 *
 * @property rawValue Original unmodified string decoded from the barcode.
 * @property format Detected barcode format.
 * @property type Semantic payload classification.
 * @property payload Typed parsed payload matching [type].
 * @property timestampMs Epoch timestamp in milliseconds when the code was detected.
 * @property isFromImage True if produced by offline image scanning rather than live camera.
 */
data class QrResult @JvmOverloads constructor(
    val rawValue: String,
    val format: QrFormat,
    val type: QrContentType,
    val payload: QrPayload,
    val timestampMs: Long = System.currentTimeMillis(),
    val isFromImage: Boolean = false,
) {
    /**
     * Convenience alias for [rawValue] matching the concise public API.
     */
    val content: String
        get() = rawValue
}
