package com.websinaro.qr.sdk

import org.junit.Assert.assertEquals
import org.junit.Test

class QrImageScannerSafetyTest {

    @Test
    fun computesSafeInSampleSizeForLargeImages() {
        assertEquals(1, QrImageScanner.calculateInSampleSize(1280, 720, 2048))
        assertEquals(1, QrImageScanner.calculateInSampleSize(2048, 2048, 2048))
        assertEquals(2, QrImageScanner.calculateInSampleSize(4000, 3000, 2048))
        assertEquals(4, QrImageScanner.calculateInSampleSize(8000, 6000, 2048))
    }
}
