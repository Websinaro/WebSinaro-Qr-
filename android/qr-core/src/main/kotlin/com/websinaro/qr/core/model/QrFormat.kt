package com.websinaro.qr.core.model

/**
 * Supported barcode and QR formats.
 *
 * Designed to stay independent of ML Kit types so `qr-core` has zero ML Kit dependency.
 */
enum class QrFormat(val wireName: String) {
    QR_CODE("qr_code"),
    AZTEC("aztec"),
    DATA_MATRIX("data_matrix"),
    PDF417("pdf417"),
    CODE_128("code_128"),
    CODE_39("code_39"),
    CODE_93("code_93"),
    CODABAR("codabar"),
    EAN_13("ean_13"),
    EAN_8("ean_8"),
    ITF("itf"),
    UPC_A("upc_a"),
    UPC_E("upc_e"),
    UNKNOWN("unknown");

    companion object {
        @JvmStatic
        fun fromWireName(value: String?): QrFormat =
            entries.firstOrNull { it.wireName.equals(value, ignoreCase = true) } ?: UNKNOWN
    }
}
