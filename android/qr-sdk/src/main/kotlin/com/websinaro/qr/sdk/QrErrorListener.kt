package com.websinaro.qr.sdk

import com.websinaro.qr.core.model.QrError

/**
 * Callback invoked when a scanner error occurs.
 */
fun interface QrErrorListener {
    fun onError(error: QrError)
}
