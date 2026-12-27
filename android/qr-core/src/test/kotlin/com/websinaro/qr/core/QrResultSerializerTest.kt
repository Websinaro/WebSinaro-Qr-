package com.websinaro.qr.core

import com.websinaro.qr.core.model.QrContentType
import com.websinaro.qr.core.model.QrError
import com.websinaro.qr.core.model.QrErrorCode
import com.websinaro.qr.core.model.QrFormat
import com.websinaro.qr.core.model.QrPayload
import com.websinaro.qr.core.model.QrResult
import com.websinaro.qr.core.util.QrResultSerializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QrResultSerializerTest {

    @Test
    fun serializesUrlResultToMapAndJson() {
        val raw = "https://websinaro.com/docs"
        val result = QrResult(
            rawValue = raw,
            format = QrFormat.QR_CODE,
            type = QrContentType.URL,
            payload = QrPayload.Url(url = raw, scheme = "https", host = "websinaro.com"),
            timestampMs = 1700000000000L,
            isFromImage = true,
        )

        val map = QrResultSerializer.toMap(result)
        assertEquals(raw, map["rawValue"])
        assertEquals(raw, map["content"])
        assertEquals("qr_code", map["format"])
        assertEquals("url", map["type"])
        assertEquals(1700000000000L, map["timestampMs"])
        assertEquals(true, map["isFromImage"])

        val json = QrResultSerializer.toJson(result)
        assertTrue(json.contains("\"rawValue\":\"https://websinaro.com/docs\""))
        assertTrue(json.contains("\"format\":\"qr_code\""))
        assertTrue(json.contains("\"isFromImage\":true"))
    }

    @Test
    fun serializesErrorToMap() {
        val error = QrError(QrErrorCode.PERMISSION_DENIED, "Camera permission denied")
        val map = QrResultSerializer.errorToMap(error)
        assertEquals("permission_denied", map["code"])
        assertEquals("Camera permission denied", map["message"])
    }
}
