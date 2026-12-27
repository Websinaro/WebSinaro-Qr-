package com.websinaro.qr.core

import com.websinaro.qr.core.model.QrContentType
import com.websinaro.qr.core.model.QrPayload
import com.websinaro.qr.core.parser.QrPayloadParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QrSecurityTest {

    @Test
    fun rejectsOversizedPayloadAsUnknown() {
        val huge = "https://websinaro.com/" + "a".repeat(QrPayloadParser.MAX_RAW_LENGTH + 1)
        val payload = QrPayloadParser.parse(huge)
        assertTrue(payload is QrPayload.Unknown)
        assertEquals(QrContentType.UNKNOWN, payload.type)
    }

    @Test
    fun rejectsOutOfRangeGeoCoordinates() {
        val invalidLat = QrPayloadParser.parse("geo:95.0,76.2")
        val invalidLon = QrPayloadParser.parse("geo:9.9,190.0")
        assertTrue(invalidLat is QrPayload.Unknown)
        assertTrue(invalidLon is QrPayload.Unknown)
    }

    @Test
    fun masksWifiPasswordInToString() {
        val wifi = QrPayloadParser.parse("WIFI:T:WPA;S:CorpNet;P:SuperSecret123;;") as QrPayload.Wifi
        val printed = wifi.toString()
        assertFalse(printed.contains("SuperSecret123"))
        assertTrue(printed.contains("***"))
    }

    @Test
    fun capsMultiValueVCardFields() {
        val phones = (1..50).joinToString("\n") { "TEL:+155500000$it" }
        val vcard = "BEGIN:VCARD\nVERSION:3.0\nFN:Stress\n$phones\nEND:VCARD"
        val contact = QrPayloadParser.parse(vcard) as QrPayload.Contact
        assertEquals(QrPayloadParser.MAX_MULTI_VALUE_FIELDS, contact.phones.size)
    }

    @Test
    fun doesNotClassifyJavaScriptOrFileSchemeAsUrl() {
        val js = QrPayloadParser.parse("javascript://comment%0aalert(1)")
        val file = QrPayloadParser.parse("file:///etc/passwd")
        assertFalse(js is QrPayload.Url)
        assertFalse(file is QrPayload.Url)
    }
}
