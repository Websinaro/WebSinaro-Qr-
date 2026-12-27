package com.websinaro.qr.sdk

import com.websinaro.qr.core.model.QrScannerState

/**
 * Callback invoked when the scanner lifecycle state changes.
 */
fun interface QrStateListener {
    fun onStateChanged(state: QrScannerState)
}
