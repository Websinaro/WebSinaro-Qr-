package com.websinaro.qr.core.model

/**
 * Semantic category of a scanned QR payload.
 */
enum class QrContentType(val wireName: String) {
    URL("url"),
    TEXT("text"),
    WIFI("wifi"),
    EMAIL("email"),
    PHONE("phone"),
    SMS("sms"),
    CONTACT("contact"),
    GEO("geo"),
    CALENDAR_EVENT("calendar_event"),
    UNKNOWN("unknown");

    companion object {
        @JvmStatic
        fun fromWireName(value: String?): QrContentType =
            entries.firstOrNull { it.wireName.equals(value, ignoreCase = true) } ?: UNKNOWN
    }
}
