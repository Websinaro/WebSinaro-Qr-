package com.websinaro.qr.core.model

/**
 * Immutable configuration for a QR scanner session.
 *
 * Java-friendly via [@JvmOverloads] and [Builder].
 */
data class QrConfig @JvmOverloads constructor(
    val supportedFormats: Set<QrFormat> = setOf(QrFormat.QR_CODE),
    val scanMode: QrScanMode = QrScanMode.CONTINUOUS,
    val cameraFacing: QrCameraFacing = QrCameraFacing.BACK,
    val duplicateTimeoutMs: Long = DEFAULT_DUPLICATE_TIMEOUT_MS,
    val enableDuplicateFilter: Boolean = true,
    val enableTorchByDefault: Boolean = false,
    val enableAutoFocus: Boolean = true,
    val enableTapToFocus: Boolean = true,
) {
    init {
        require(supportedFormats.isNotEmpty()) {
            "supportedFormats must not be empty."
        }
        require(duplicateTimeoutMs >= 0L) {
            "duplicateTimeoutMs must be >= 0, got $duplicateTimeoutMs."
        }
    }

    /**
     * Java-friendly builder for [QrConfig].
     */
    class Builder {
        private var supportedFormats: Set<QrFormat> = setOf(QrFormat.QR_CODE)
        private var scanMode: QrScanMode = QrScanMode.CONTINUOUS
        private var cameraFacing: QrCameraFacing = QrCameraFacing.BACK
        private var duplicateTimeoutMs: Long = DEFAULT_DUPLICATE_TIMEOUT_MS
        private var enableDuplicateFilter: Boolean = true
        private var enableTorchByDefault: Boolean = false
        private var enableAutoFocus: Boolean = true
        private var enableTapToFocus: Boolean = true

        fun setSupportedFormats(formats: Set<QrFormat>): Builder = apply {
            this.supportedFormats = formats.toSet()
        }

        fun setScanMode(mode: QrScanMode): Builder = apply {
            this.scanMode = mode
        }

        fun setCameraFacing(facing: QrCameraFacing): Builder = apply {
            this.cameraFacing = facing
        }

        fun setDuplicateTimeoutMs(timeoutMs: Long): Builder = apply {
            this.duplicateTimeoutMs = timeoutMs
        }

        fun setEnableDuplicateFilter(enabled: Boolean): Builder = apply {
            this.enableDuplicateFilter = enabled
        }

        fun setEnableTorchByDefault(enabled: Boolean): Builder = apply {
            this.enableTorchByDefault = enabled
        }

        fun setEnableAutoFocus(enabled: Boolean): Builder = apply {
            this.enableAutoFocus = enabled
        }

        fun setEnableTapToFocus(enabled: Boolean): Builder = apply {
            this.enableTapToFocus = enabled
        }

        fun build(): QrConfig = QrConfig(
            supportedFormats = supportedFormats,
            scanMode = scanMode,
            cameraFacing = cameraFacing,
            duplicateTimeoutMs = duplicateTimeoutMs,
            enableDuplicateFilter = enableDuplicateFilter,
            enableTorchByDefault = enableTorchByDefault,
            enableAutoFocus = enableAutoFocus,
            enableTapToFocus = enableTapToFocus,
        )
    }

    companion object {
        const val DEFAULT_DUPLICATE_TIMEOUT_MS: Long = 1_500L

        @JvmStatic
        fun builder(): Builder = Builder()

        @JvmStatic
        fun defaults(): QrConfig = QrConfig()
    }
}
