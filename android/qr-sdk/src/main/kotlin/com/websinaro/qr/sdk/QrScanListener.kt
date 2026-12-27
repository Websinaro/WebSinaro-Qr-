package com.websinaro.qr.sdk

import com.websinaro.qr.core.model.QrResult

/**
 * Callback invoked when a QR code or barcode is detected.
 *
 * Designed as a Java-friendly SAM functional interface.
 */
fun interface QrScanListener {
    fun onResult(result: QrResult)
}
