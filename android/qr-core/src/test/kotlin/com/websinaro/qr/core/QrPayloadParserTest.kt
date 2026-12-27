package com.websinaro.qr.core

import com.websinaro.qr.core.model.QrContentType
import com.websinaro.qr.core.model.QrPayload
import com.websinaro.qr.core.parser.QrPayloadParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QrPayloadParserTest {

    @Test
    fun parsesHttpsUrl() {
        val payload = QrPayloadParser.parse("https://websinaro.com/qr?ref=sdk")
        assertTrue(payload is QrPayload.Url)
        val url = payload as QrPayload.Url
        assertEquals(QrContentType.URL, url.type)
        assertEquals("https://websinaro.com/qr?ref=sdk", url.url)
        assertEquals("https", url.scheme)
        assertEquals("websinaro.com", url.host)
    }

    @Test
    fun parsesHttpUrl() {
        val payload = QrPayloadParser.parse("http://example.org/test")
        assertTrue(payload is QrPayload.Url)
        val url = payload as QrPayload.Url
        assertEquals("http", url.scheme)
        assertEquals("example.org", url.host)
    }

    @Test
    fun parsesWifiWpaWithHiddenFlag() {
        val payload = QrPayloadParser.parse("WIFI:T:WPA;S:WebSinaroOffice;P:S3cr3t\\;Pass;H:true;;")
        assertTrue(payload is QrPayload.Wifi)
        val wifi = payload as QrPayload.Wifi
        assertEquals(QrContentType.WIFI, wifi.type)
        assertEquals("WebSinaroOffice", wifi.ssid)
        assertEquals("S3cr3t;Pass", wifi.password)
        assertEquals("WPA", wifi.encryption)
        assertTrue(wifi.isHidden)
    }

    @Test
    fun parsesWifiOpenNetwork() {
        val payload = QrPayloadParser.parse("WIFI:T:nopass;S:GuestWiFi;;")
        assertTrue(payload is QrPayload.Wifi)
        val wifi = payload as QrPayload.Wifi
        assertEquals("GuestWiFi", wifi.ssid)
        assertNull(wifi.password)
        assertEquals("nopass", wifi.encryption)
        assertFalse(wifi.isHidden)
    }

    @Test
    fun parsesMailtoWithQueryParams() {
        val payload = QrPayloadParser.parse(
            "mailto:dev@websinaro.com?subject=SDK%20Help&body=Hello%20Team&cc=lead@websinaro.com"
        )
        assertTrue(payload is QrPayload.Email)
        val email = payload as QrPayload.Email
        assertEquals(QrContentType.EMAIL, email.type)
        assertEquals("dev@websinaro.com", email.address)
        assertEquals("SDK Help", email.subject)
        assertEquals("Hello Team", email.body)
        assertEquals("lead@websinaro.com", email.cc)
    }

    @Test
    fun parsesMatmsgEmail() {
        val payload = QrPayloadParser.parse("MATMSG:TO:info@websinaro.com;SUB:Hi;BODY:Message text;;")
        assertTrue(payload is QrPayload.Email)
        val email = payload as QrPayload.Email
        assertEquals("info@websinaro.com", email.address)
        assertEquals("Hi", email.subject)
        assertEquals("Message text", email.body)
    }

    @Test
    fun parsesBareEmail() {
        val payload = QrPayloadParser.parse("contact@websinaro.com")
        assertTrue(payload is QrPayload.Email)
        assertEquals("contact@websinaro.com", (payload as QrPayload.Email).address)
    }

    @Test
    fun parsesPhoneNumber() {
        val payload = QrPayloadParser.parse("tel:+919876543210")
        assertTrue(payload is QrPayload.Phone)
        val phone = payload as QrPayload.Phone
        assertEquals(QrContentType.PHONE, phone.type)
        assertEquals("+919876543210", phone.number)
    }

    @Test
    fun parsesSmstoPayload() {
        val payload = QrPayloadParser.parse("SMSTO:+919876543210:Hello there")
        assertTrue(payload is QrPayload.Sms)
        val sms = payload as QrPayload.Sms
        assertEquals(QrContentType.SMS, sms.type)
        assertEquals("+919876543210", sms.number)
        assertEquals("Hello there", sms.message)
    }

    @Test
    fun parsesSmsUriPayload() {
        val payload = QrPayloadParser.parse("sms:+15551234567?body=Ping%20me")
        assertTrue(payload is QrPayload.Sms)
        val sms = payload as QrPayload.Sms
        assertEquals("+15551234567", sms.number)
        assertEquals("Ping me", sms.message)
    }

    @Test
    fun parsesVCardContact() {
        val vcard = """
            BEGIN:VCARD
            VERSION:3.0
            N:Doe;Jane;;;
            FN:Jane Doe
            ORG:WebSinaro
            TITLE:Lead Engineer
            TEL:+919876543210
            EMAIL:jane@websinaro.com
            URL:https://websinaro.com
            ADR:;;123 Tech Park;Kochi;KL;682001;India
            END:VCARD
        """.trimIndent()
        val payload = QrPayloadParser.parse(vcard)
        assertTrue(payload is QrPayload.Contact)
        val contact = payload as QrPayload.Contact
        assertEquals(QrContentType.CONTACT, contact.type)
        assertEquals("Jane Doe", contact.fullName)
        assertEquals("WebSinaro", contact.organization)
        assertEquals("Lead Engineer", contact.title)
        assertEquals(listOf("+919876543210"), contact.phones)
        assertEquals(listOf("jane@websinaro.com"), contact.emails)
        assertEquals(listOf("https://websinaro.com"), contact.urls)
        assertNotNull(contact.address)
    }

    @Test
    fun parsesGeoCoordinates() {
        val payload = QrPayloadParser.parse("geo:9.9312,76.2673,10.5?q=Kochi")
        assertTrue(payload is QrPayload.Geo)
        val geo = payload as QrPayload.Geo
        assertEquals(QrContentType.GEO, geo.type)
        assertEquals(9.9312, geo.latitude, 0.0001)
        assertEquals(76.2673, geo.longitude, 0.0001)
        assertEquals(10.5, geo.altitude!!, 0.0001)
        assertEquals("Kochi", geo.query)
    }

    @Test
    fun parsesCalendarEvent() {
        val event = """
            BEGIN:VCALENDAR
            VERSION:2.0
            BEGIN:VEVENT
            SUMMARY:SDK Release Sync
            DESCRIPTION:Review v1.0 checklist
            LOCATION:Kochi HQ
            DTSTART:20261230T090000Z
            DTEND:20261230T100000Z
            ORGANIZER:mailto:team@websinaro.com
            END:VEVENT
            END:VCALENDAR
        """.trimIndent()
        val payload = QrPayloadParser.parse(event)
        assertTrue(payload is QrPayload.CalendarEvent)
        val cal = payload as QrPayload.CalendarEvent
        assertEquals(QrContentType.CALENDAR_EVENT, cal.type)
        assertEquals("SDK Release Sync", cal.summary)
        assertEquals("Review v1.0 checklist", cal.description)
        assertEquals("Kochi HQ", cal.location)
        assertEquals("20261230T090000Z", cal.start)
        assertEquals("20261230T100000Z", cal.end)
        assertEquals("team@websinaro.com", cal.organizer)
    }

    @Test
    fun parsesPlainText() {
        val payload = QrPayloadParser.parse("QazvuWork-Asset-42")
        assertTrue(payload is QrPayload.Text)
        assertEquals("QazvuWork-Asset-42", (payload as QrPayload.Text).text)
    }

    @Test
    fun parsesBlankAsUnknown() {
        val payload = QrPayloadParser.parse("   ")
        assertTrue(payload is QrPayload.Unknown)
        assertEquals(QrContentType.UNKNOWN, payload.type)
    }
}
