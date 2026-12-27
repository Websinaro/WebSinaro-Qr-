package com.websinaro.qr.core.model

/**
 * Lifecycle state of a [com.websinaro.qr.sdk.QrScanner] instance.
 */
enum class QrScannerState(val wireName: String) {
    IDLE("idle"),
    STARTING("starting"),
    SCANNING("scanning"),
    STOPPED("stopped"),
    ERROR("error"),
    RELEASED("released");

    companion object {
        @JvmStatic
        fun fromWireName(value: String?): QrScannerState =
            entries.firstOrNull { it.wireName.equals(value, ignoreCase = true) } ?: IDLE
    }
}
