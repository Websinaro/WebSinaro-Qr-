package com.websinaro.qr.core.parser

import com.websinaro.qr.core.model.QrPayload
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

/**
 * Pure Kotlin parser that classifies and extracts structured fields from raw QR payloads.
 *
 * Hardened against oversized payloads, ReDoS backtracking, unbounded vCard/query lists,
 * and out-of-range coordinates. Never triggers side effects or launches external intents.
 */
object QrPayloadParser {

    /** Maximum raw payload length parsed into structured fields (standard QR v40 max is ~4,296 chars). */
    const val MAX_RAW_LENGTH: Int = 16_384
    const val MAX_STRUCTURED_LINES: Int = 200
    const val MAX_QUERY_PARAMS: Int = 32
    const val MAX_MULTI_VALUE_FIELDS: Int = 20

    private val ALLOWED_URL_SCHEMES = setOf("http", "https", "ftp")
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,63}$")

    /**
     * Parses [rawValue] into a strongly-typed [QrPayload].
     */
    @JvmStatic
    fun parse(rawValue: String): QrPayload {
        if (rawValue.isBlank() || rawValue.length > MAX_RAW_LENGTH) {
            return QrPayload.Unknown(rawValue)
        }

        val trimmed = rawValue.trim()
        val upper = trimmed.uppercase()

        return when {
            upper.startsWith("WIFI:") -> parseWifi(trimmed)
            upper.startsWith("BEGIN:VCARD") -> parseVCard(trimmed)
            upper.startsWith("BEGIN:VEVENT") || upper.startsWith("BEGIN:VCALENDAR") ->
                parseCalendarEvent(trimmed)
            upper.startsWith("MAILTO:") -> parseMailto(trimmed)
            upper.startsWith("MATMSG:") -> parseMatmsg(trimmed)
            upper.startsWith("SMSTO:") || upper.startsWith("SMS:") -> parseSms(trimmed)
            upper.startsWith("TEL:") -> parsePhone(trimmed)
            upper.startsWith("GEO:") -> parseGeo(trimmed)
            isCandidateUrl(trimmed) -> parseUrl(trimmed)
            isSimpleEmail(trimmed) -> QrPayload.Email(address = trimmed)
            containsMostlyControlChars(trimmed) -> QrPayload.Unknown(rawValue)
            else -> QrPayload.Text(text = trimmed)
        }
    }

    private fun isCandidateUrl(value: String): Boolean {
        if (value.any { it.isWhitespace() }) return false
        val sep = value.indexOf("://")
        if (sep <= 0) return false
        val scheme = value.substring(0, sep).lowercase()
        return scheme in ALLOWED_URL_SCHEMES
    }

    private fun isSimpleEmail(value: String): Boolean {
        if (value.length > 254 || value.any { it.isWhitespace() }) return false
        return EMAIL_REGEX.matches(value)
    }

    private fun parseUrl(value: String): QrPayload {
        return try {
            val uri = URI(value)
            val scheme = uri.scheme?.lowercase()
            val host = uri.host?.lowercase()
            if (scheme !in ALLOWED_URL_SCHEMES || host.isNullOrBlank()) {
                QrPayload.Text(text = value)
            } else {
                QrPayload.Url(
                    url = value,
                    scheme = scheme,
                    host = host,
                )
            }
        } catch (_: Exception) {
            QrPayload.Text(text = value)
        }
    }

    private fun parseWifi(value: String): QrPayload {
        val body = value.substring(5) // strip "WIFI:"
        val fields = splitEscaped(body, ';')
        var ssid: String? = null
        var password: String? = null
        var encryption = "nopass"
        var isHidden = false

        for (field in fields) {
            if (field.isEmpty()) continue
            val sep = findUnescapedColon(field)
            if (sep <= 0) continue
            val key = field.substring(0, sep).uppercase()
            val rawVal = unescapeWifi(field.substring(sep + 1))
            when (key) {
                "S" -> ssid = rawVal
                "P" -> password = rawVal.ifEmpty { null }
                "T" -> encryption = rawVal.ifEmpty { "nopass" }
                "H" -> isHidden = rawVal.equals("true", ignoreCase = true)
            }
        }

        return if (ssid.isNullOrEmpty()) {
            QrPayload.Unknown(value)
        } else {
            QrPayload.Wifi(
                ssid = ssid,
                password = password,
                encryption = encryption,
                isHidden = isHidden,
            )
        }
    }

    private fun parseMailto(value: String): QrPayload {
        val withoutScheme = value.substring(7) // strip "mailto:"
        val qIdx = withoutScheme.indexOf('?')
        val addressPart = if (qIdx >= 0) withoutScheme.substring(0, qIdx) else withoutScheme
        val queryPart = if (qIdx >= 0) withoutScheme.substring(qIdx + 1) else ""

        val params = parseQueryParams(queryPart)
        val address = urlDecode(addressPart).trim()
        if (address.isEmpty()) return QrPayload.Unknown(value)

        return QrPayload.Email(
            address = address,
            subject = params["subject"],
            body = params["body"],
            cc = params["cc"],
        )
    }

    private fun parseMatmsg(value: String): QrPayload {
        val body = value.substring(7) // strip "MATMSG:"
        val fields = splitEscaped(body, ';')
        var to: String? = null
        var sub: String? = null
        var msgBody: String? = null

        for (field in fields) {
            if (field.isEmpty()) continue
            val sep = findUnescapedColon(field)
            if (sep <= 0) continue
            val key = field.substring(0, sep).uppercase()
            val v = unescapeWifi(field.substring(sep + 1))
            when (key) {
                "TO" -> to = v
                "SUB" -> sub = v
                "BODY" -> msgBody = v
            }
        }

        return if (to.isNullOrBlank()) {
            QrPayload.Unknown(value)
        } else {
            QrPayload.Email(
                address = to.trim(),
                subject = sub?.ifEmpty { null },
                body = msgBody?.ifEmpty { null },
            )
        }
    }

    private fun parsePhone(value: String): QrPayload {
        val number = value.substring(4).trim()
        return if (number.isEmpty()) QrPayload.Unknown(value) else QrPayload.Phone(number = number)
    }

    private fun parseSms(value: String): QrPayload {
        val isSmsto = value.uppercase().startsWith("SMSTO:")
        val rest = if (isSmsto) value.substring(6) else value.substring(4)

        return if (isSmsto) {
            val sep = rest.indexOf(':')
            if (sep >= 0) {
                val number = rest.substring(0, sep).trim()
                val msg = rest.substring(sep + 1).ifEmpty { null }
                if (number.isEmpty()) QrPayload.Unknown(value)
                else QrPayload.Sms(number = number, message = msg)
            } else {
                if (rest.isBlank()) QrPayload.Unknown(value)
                else QrPayload.Sms(number = rest.trim())
            }
        } else {
            val qIdx = rest.indexOf('?')
            val number = (if (qIdx >= 0) rest.substring(0, qIdx) else rest).trim()
            val params = if (qIdx >= 0) parseQueryParams(rest.substring(qIdx + 1)) else emptyMap()
            if (number.isEmpty()) QrPayload.Unknown(value)
            else QrPayload.Sms(number = number, message = params["body"])
        }
    }

    private fun parseGeo(value: String): QrPayload {
        val rest = value.substring(4) // strip "geo:"
        val qIdx = rest.indexOf('?')
        val coordsPart = if (qIdx >= 0) rest.substring(0, qIdx) else rest
        val params = if (qIdx >= 0) parseQueryParams(rest.substring(qIdx + 1)) else emptyMap()

        val parts = coordsPart.split(',')
        if (parts.size < 2) return QrPayload.Unknown(value)

        val lat = parts[0].trim().toDoubleOrNull() ?: return QrPayload.Unknown(value)
        val lon = parts[1].trim().toDoubleOrNull() ?: return QrPayload.Unknown(value)
        if (!lat.isFinite() || !lon.isFinite() || lat !in -90.0..90.0 || lon !in -180.0..180.0) {
            return QrPayload.Unknown(value)
        }
        val alt = parts.getOrNull(2)?.trim()?.toDoubleOrNull()?.takeIf { it.isFinite() }

        return QrPayload.Geo(
            latitude = lat,
            longitude = lon,
            altitude = alt,
            query = params["q"],
        )
    }

    private fun parseVCard(value: String): QrPayload {
        val lines = unfoldLines(value)
        var fullName: String? = null
        var structuredName: String? = null
        var organization: String? = null
        var title: String? = null
        val phones = mutableListOf<String>()
        val emails = mutableListOf<String>()
        val urls = mutableListOf<String>()
        var address: String? = null
        var note: String? = null

        for (line in lines) {
            val sep = line.indexOf(':')
            if (sep <= 0) continue
            val rawKey = line.substring(0, sep).uppercase()
            val key = rawKey.substringBefore(';')
            val propVal = line.substring(sep + 1).trim()
            if (propVal.isEmpty()) continue

            when (key) {
                "FN" -> fullName = unescapeVCard(propVal)
                "N" -> {
                    val nameParts = propVal.split(';').map { it.trim() }.filter { it.isNotEmpty() }
                    structuredName = if (nameParts.size >= 2) {
                        "${nameParts[1]} ${nameParts[0]}"
                    } else {
                        nameParts.firstOrNull()
                    }
                }
                "ORG" -> organization = unescapeVCard(propVal.replace(';', ' ').trim())
                "TITLE" -> title = unescapeVCard(propVal)
                "TEL" -> if (phones.size < MAX_MULTI_VALUE_FIELDS) phones.add(propVal)
                "EMAIL" -> if (emails.size < MAX_MULTI_VALUE_FIELDS) emails.add(propVal)
                "URL" -> if (urls.size < MAX_MULTI_VALUE_FIELDS) urls.add(propVal)
                "ADR" -> {
                    address = propVal.split(';')
                        .map { unescapeVCard(it.trim()) }
                        .filter { it.isNotEmpty() }
                        .joinToString(", ")
                }
                "NOTE" -> note = unescapeVCard(propVal)
            }
        }

        return QrPayload.Contact(
            fullName = fullName ?: structuredName,
            organization = organization,
            title = title,
            phones = phones,
            emails = emails,
            urls = urls,
            address = address,
            note = note,
        )
    }

    private fun parseCalendarEvent(value: String): QrPayload {
        val lines = unfoldLines(value)
        var inEvent = !value.uppercase().contains("BEGIN:VEVENT")
        var summary: String? = null
        var description: String? = null
        var location: String? = null
        var start: String? = null
        var end: String? = null
        var organizer: String? = null

        for (line in lines) {
            val upperLine = line.uppercase()
            if (upperLine == "BEGIN:VEVENT") {
                inEvent = true
                continue
            }
            if (upperLine == "END:VEVENT") {
                break
            }
            if (!inEvent) continue

            val sep = line.indexOf(':')
            if (sep <= 0) continue
            val key = line.substring(0, sep).uppercase().substringBefore(';')
            val propVal = line.substring(sep + 1).trim()
            if (propVal.isEmpty()) continue

            when (key) {
                "SUMMARY" -> summary = unescapeVCard(propVal)
                "DESCRIPTION" -> description = unescapeVCard(propVal)
                "LOCATION" -> location = unescapeVCard(propVal)
                "DTSTART" -> start = propVal
                "DTEND" -> end = propVal
                "ORGANIZER" -> organizer = propVal.removePrefix("mailto:").removePrefix("MAILTO:")
            }
        }

        return QrPayload.CalendarEvent(
            summary = summary,
            description = description,
            location = location,
            start = start,
            end = end,
            organizer = organizer,
        )
    }

    private fun unfoldLines(text: String): List<String> {
        val normalized = text.replace("\r\n", "\n").replace("\r", "\n")
        val result = mutableListOf<String>()
        for (line in normalized.split('\n')) {
            if (result.size >= MAX_STRUCTURED_LINES) break
            if ((line.startsWith(' ') || line.startsWith('\t')) && result.isNotEmpty()) {
                result[result.lastIndex] = result.last() + line.substring(1)
            } else if (line.isNotEmpty()) {
                result.add(line)
            }
        }
        return result
    }

    private fun splitEscaped(input: String, delimiter: Char): List<String> {
        val parts = mutableListOf<String>()
        val current = StringBuilder()
        var escaped = false
        for (ch in input) {
            when {
                escaped -> {
                    current.append('\\').append(ch)
                    escaped = false
                }
                ch == '\\' -> escaped = true
                ch == delimiter -> {
                    parts.add(current.toString())
                    current.setLength(0)
                }
                else -> current.append(ch)
            }
        }
        if (escaped) current.append('\\')
        if (current.isNotEmpty()) parts.add(current.toString())
        return parts
    }

    private fun findUnescapedColon(input: String): Int {
        var escaped = false
        for (i in input.indices) {
            val ch = input[i]
            when {
                escaped -> escaped = false
                ch == '\\' -> escaped = true
                ch == ':' -> return i
            }
        }
        return -1
    }

    private fun unescapeWifi(value: String): String {
        val sb = StringBuilder(value.length)
        var i = 0
        while (i < value.length) {
            if (value[i] == '\\' && i + 1 < value.length) {
                sb.append(value[i + 1])
                i += 2
            } else {
                sb.append(value[i])
                i += 1
            }
        }
        return sb.toString()
    }

    private fun unescapeVCard(value: String): String =
        value.replace("\\n", "\n")
            .replace("\\N", "\n")
            .replace("\\,", ",")
            .replace("\\;", ";")
            .replace("\\\\", "\\")

    private fun parseQueryParams(query: String): Map<String, String> {
        if (query.isBlank()) return emptyMap()
        val map = mutableMapOf<String, String>()
        for (pair in query.split('&')) {
            if (map.size >= MAX_QUERY_PARAMS) break
            val idx = pair.indexOf('=')
            if (idx > 0) {
                val key = urlDecode(pair.substring(0, idx)).lowercase()
                val value = urlDecode(pair.substring(idx + 1))
                map[key] = value
            }
        }
        return map
    }

    private fun urlDecode(value: String): String =
        try {
            URLDecoder.decode(value, StandardCharsets.UTF_8.name())
        } catch (_: Exception) {
            value
        }

    private fun containsMostlyControlChars(value: String): Boolean {
        val controlCount = value.count { it.code < 0x20 && it != '\n' && it != '\r' && it != '\t' }
        return controlCount > 0 && controlCount.toDouble() / value.length > 0.3
    }
}
