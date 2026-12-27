package com.websinaro.qr.core.model

/**
 * Scanning mode controlling how results are emitted after a successful detection.
 */
enum class QrScanMode(val wireName: String) {
    /** Keeps scanning and emits every non-duplicate result. */
    CONTINUOUS("continuous"),

    /** Emits the first detected result and automatically pauses/stops scanning. */
    SINGLE("single");

    companion object {
        @JvmStatic
        fun fromWireName(value: String?): QrScanMode =
            entries.firstOrNull { it.wireName.equals(value, ignoreCase = true) } ?: CONTINUOUS
    }
}
