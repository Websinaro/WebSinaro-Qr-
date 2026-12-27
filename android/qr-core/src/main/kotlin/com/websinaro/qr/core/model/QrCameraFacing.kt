package com.websinaro.qr.core.model

/**
 * Camera lens facing direction.
 */
enum class QrCameraFacing(val wireName: String) {
    BACK("back"),
    FRONT("front");

    fun toggled(): QrCameraFacing = if (this == BACK) FRONT else BACK

    companion object {
        @JvmStatic
        fun fromWireName(value: String?): QrCameraFacing =
            entries.firstOrNull { it.wireName.equals(value, ignoreCase = true) } ?: BACK
    }
}
