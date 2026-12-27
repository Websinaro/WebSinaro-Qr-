package com.websinaro.qr.core

import com.websinaro.qr.core.model.QrCameraFacing
import com.websinaro.qr.core.model.QrConfig
import com.websinaro.qr.core.model.QrFormat
import com.websinaro.qr.core.model.QrScanMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QrConfigTest {

    @Test
    fun defaultConfigHasExpectedValues() {
        val config = QrConfig.defaults()
        assertEquals(setOf(QrFormat.QR_CODE), config.supportedFormats)
        assertEquals(QrScanMode.CONTINUOUS, config.scanMode)
        assertEquals(QrCameraFacing.BACK, config.cameraFacing)
        assertEquals(1_500L, config.duplicateTimeoutMs)
        assertTrue(config.enableDuplicateFilter)
        assertFalse(config.enableTorchByDefault)
        assertTrue(config.enableAutoFocus)
        assertTrue(config.enableTapToFocus)
    }

    @Test
    fun builderProducesCustomConfig() {
        val config = QrConfig.builder()
            .setSupportedFormats(setOf(QrFormat.QR_CODE, QrFormat.EAN_13))
            .setScanMode(QrScanMode.SINGLE)
            .setCameraFacing(QrCameraFacing.FRONT)
            .setDuplicateTimeoutMs(3_000L)
            .setEnableDuplicateFilter(false)
            .setEnableTorchByDefault(true)
            .setEnableAutoFocus(false)
            .setEnableTapToFocus(false)
            .build()

        assertEquals(setOf(QrFormat.QR_CODE, QrFormat.EAN_13), config.supportedFormats)
        assertEquals(QrScanMode.SINGLE, config.scanMode)
        assertEquals(QrCameraFacing.FRONT, config.cameraFacing)
        assertEquals(3_000L, config.duplicateTimeoutMs)
        assertFalse(config.enableDuplicateFilter)
        assertTrue(config.enableTorchByDefault)
        assertFalse(config.enableAutoFocus)
        assertFalse(config.enableTapToFocus)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsEmptySupportedFormats() {
        QrConfig(supportedFormats = emptySet())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeDuplicateTimeout() {
        QrConfig(duplicateTimeoutMs = -100L)
    }
}
