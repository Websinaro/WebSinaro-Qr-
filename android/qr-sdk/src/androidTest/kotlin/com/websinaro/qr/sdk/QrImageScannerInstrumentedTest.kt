package com.websinaro.qr.sdk

import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.websinaro.qr.core.model.QrErrorCode
import com.websinaro.qr.core.model.QrScannerException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented tests executed on an Android emulator or physical device.
 * Physical camera preview & torch checks require real camera hardware.
 */
@RunWith(AndroidJUnit4::class)
class QrImageScannerInstrumentedTest {

    @Test
    fun scanBlankBitmapReturnsEmptyList() = runBlocking {
        val bitmap = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888)
        try {
            val results = QrImageScanner.scanBitmap(bitmap)
            assertTrue(results.isEmpty())
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    fun scanMissingFileThrowsInvalidImage() = runBlocking {
        try {
            QrImageScanner.scanFilePath("/nonexistent/path/qr.png")
            fail("Expected QrScannerException for missing file")
        } catch (e: QrScannerException) {
            assertEquals(QrErrorCode.INVALID_IMAGE, e.code)
        }
    }

    @Test
    fun scanRecycledBitmapThrowsInvalidImage() = runBlocking {
        val bitmap = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
        bitmap.recycle()
        try {
            QrImageScanner.scanBitmap(bitmap)
            fail("Expected QrScannerException for recycled bitmap")
        } catch (e: QrScannerException) {
            assertEquals(QrErrorCode.INVALID_IMAGE, e.code)
        }
    }
}
