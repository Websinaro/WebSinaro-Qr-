package com.websinaro.qr.core

import com.websinaro.qr.core.model.QrContentType
import com.websinaro.qr.core.model.QrPayload
import com.websinaro.qr.core.parser.QrPayloadParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QrMalformedPayloadTest {

    @Test
    fun malformedWifiWithoutSsidMapsToUnknown() {
        val payload = QrPayloadParser.parse("WIFI:T:WPA;P:secret;;")
        assertTrue(payload is QrPayload.Unknown)
        assertEquals(QrContentType.UNKNOWN, payload.type)
    }

    @Test
    fun malformedMailtoWithoutAddressMapsToUnknown() {
        val payload = QrPayloadParser.parse("mailto:?subject=Empty")
        assertTrue(payload is QrPayload.Unknown)
    }

    @Test
    fun malformedMatmsgWithoutRecipientMapsToUnknown() {
        val payload = QrPayloadParser.parse("MATMSG:SUB:Hello;BODY:NoTo;;")
        assertTrue(payload is QrPayload.Unknown)
    }

    @Test
    fun malformedPhoneWithoutNumberMapsToUnknown() {
        val payload = QrPayloadParser.parse("tel:   ")
        assertTrue(payload is QrPayload.Unknown)
    }

    @Test
    fun malformedSmsWithoutNumberMapsToUnknown() {
        assertTrue(QrPayloadParser.parse("SMSTO::Hello") is QrPayload.Unknown)
        assertTrue(QrPayloadParser.parse("sms:?body=Hi") is QrPayload.Unknown)
    }

    @Test
    fun malformedGeoMapsToUnknown() {
        assertTrue(QrPayloadParser.parse("geo:not-a-number,76.2") is QrPayload.Unknown)
        assertTrue(QrPayloadParser.parse("geo:9.9") is QrPayload.Unknown)
        assertTrue(QrPayloadParser.parse("geo:NaN,76.2") is QrPayload.Unknown)
    }

    @Test
    fun controlCharBinaryPayloadMapsToUnknown() {
        val binary = "\u0000\u0001\u0002\u0003\u0004abc"
        val payload = QrPayloadParser.parse(binary)
        assertTrue(payload is QrPayload.Unknown)
    }
}
