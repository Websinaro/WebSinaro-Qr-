package com.websinaro.qr.core.model

/**
 * Strongly-typed parsed representation of a QR code payload.
 *
 * The original raw string is always preserved on [QrResult.rawValue].
 * WebSinaro QR Plugin never executes actions (such as opening URLs) automatically.
 */
sealed class QrPayload {
    abstract val type: QrContentType

    data class Url(
        val url: String,
        val scheme: String?,
        val host: String?,
    ) : QrPayload() {
        override val type: QrContentType = QrContentType.URL
    }

    data class Text(
        val text: String,
    ) : QrPayload() {
        override val type: QrContentType = QrContentType.TEXT
    }

    data class Wifi(
        val ssid: String,
        val password: String?,
        val encryption: String,
        val isHidden: Boolean = false,
    ) : QrPayload() {
        override val type: QrContentType = QrContentType.WIFI

        /** Masks [password] to prevent accidental credential leakage in logs or crash reports. */
        override fun toString(): String =
            "Wifi(ssid='$ssid', password=${if (password != null) "***" else "null"}, encryption='$encryption', isHidden=$isHidden)"
    }

    data class Email(
        val address: String,
        val subject: String? = null,
        val body: String? = null,
        val cc: String? = null,
    ) : QrPayload() {
        override val type: QrContentType = QrContentType.EMAIL
    }

    data class Phone(
        val number: String,
    ) : QrPayload() {
        override val type: QrContentType = QrContentType.PHONE
    }

    data class Sms(
        val number: String,
        val message: String? = null,
    ) : QrPayload() {
        override val type: QrContentType = QrContentType.SMS
    }

    data class Contact(
        val fullName: String? = null,
        val organization: String? = null,
        val title: String? = null,
        val phones: List<String> = emptyList(),
        val emails: List<String> = emptyList(),
        val urls: List<String> = emptyList(),
        val address: String? = null,
        val note: String? = null,
    ) : QrPayload() {
        override val type: QrContentType = QrContentType.CONTACT
    }

    data class Geo(
        val latitude: Double,
        val longitude: Double,
        val altitude: Double? = null,
        val query: String? = null,
    ) : QrPayload() {
        override val type: QrContentType = QrContentType.GEO
    }

    data class CalendarEvent(
        val summary: String? = null,
        val description: String? = null,
        val location: String? = null,
        val start: String? = null,
        val end: String? = null,
        val organizer: String? = null,
    ) : QrPayload() {
        override val type: QrContentType = QrContentType.CALENDAR_EVENT
    }

    data class Unknown(
        val raw: String,
    ) : QrPayload() {
        override val type: QrContentType = QrContentType.UNKNOWN
    }
}
