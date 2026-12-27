package com.websinaro.qr.core.model

/**
 * Machine-readable error codes returned by WebSinaro QR Plugin.
 */
enum class QrErrorCode(val wireName: String) {
    PERMISSION_DENIED("permission_denied"),
    CAMERA_UNAVAILABLE("camera_unavailable"),
    CAMERA_START_FAILED("camera_start_failed"),
    TORCH_UNAVAILABLE("torch_unavailable"),
    SESSION_ALREADY_ACTIVE("session_already_active"),
    SCANNER_RELEASED("scanner_released"),
    INVALID_IMAGE("invalid_image"),
    DETECTION_FAILED("detection_failed"),
    INVALID_CONFIG("invalid_config"),
    UNKNOWN("unknown");

    companion object {
        @JvmStatic
        fun fromWireName(value: String?): QrErrorCode =
            entries.firstOrNull { it.wireName.equals(value, ignoreCase = true) } ?: UNKNOWN
    }
}

/**
 * Structured error model emitted via error callbacks or Flutter error channels.
 */
data class QrError @JvmOverloads constructor(
    val code: QrErrorCode,
    val message: String,
    val cause: Throwable? = null,
) {
    fun toException(): QrScannerException = QrScannerException(this)
}

/**
 * Runtime exception wrapping a [QrError].
 */
class QrScannerException(
    val error: QrError,
) : RuntimeException(error.message, error.cause) {
    val code: QrErrorCode
        get() = error.code
}
