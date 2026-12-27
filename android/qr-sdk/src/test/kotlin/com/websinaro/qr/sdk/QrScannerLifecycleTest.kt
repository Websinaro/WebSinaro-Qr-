package com.websinaro.qr.sdk

import com.websinaro.qr.core.model.QrFormat
import com.websinaro.qr.sdk.internal.BarcodeFormatMapper
import com.google.mlkit.vision.barcode.common.Barcode
import org.junit.Assert.assertEquals
import org.junit.Test

class QrScannerLifecycleTest {

    @Test
    fun mapsAllSupportedFormatsRoundTrip() {
        val supported = QrFormat.entries.filter { it != QrFormat.UNKNOWN }
        for (format in supported) {
            val mlKit = BarcodeFormatMapper.toMlKitFormat(format)
            val roundTrip = BarcodeFormatMapper.fromMlKitFormat(mlKit)
            assertEquals("Round-trip failed for $format", format, roundTrip)
        }
    }

    @Test
    fun unknownMlKitConstantMapsToUnknownFormat() {
        assertEquals(QrFormat.UNKNOWN, BarcodeFormatMapper.fromMlKitFormat(Barcode.FORMAT_UNKNOWN))
        assertEquals(QrFormat.UNKNOWN, BarcodeFormatMapper.fromMlKitFormat(-999))
    }
}
