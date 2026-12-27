package com.websinaro.qr.core.util

import com.websinaro.qr.core.model.QrError
import com.websinaro.qr.core.model.QrPayload
import com.websinaro.qr.core.model.QrResult

/**
 * Converts core models to/from platform-neutral [Map] representations and JSON strings.
 *
 * Used by the Flutter MethodChannel/EventChannel bridge and available to host applications
 * without introducing any third-party serialization dependencies.
 */
object QrResultSerializer {

    /**
     * Converts a [QrResult] into a flat, platform-channel-compatible map.
     */
    @JvmStatic
    fun toMap(result: QrResult): Map<String, Any?> = mapOf(
        "rawValue" to result.rawValue,
        "content" to result.content,
        "format" to result.format.wireName,
        "type" to result.type.wireName,
        "timestampMs" to result.timestampMs,
        "isFromImage" to result.isFromImage,
        "payload" to payloadToMap(result.payload),
    )

    /**
     * Converts a [QrPayload] into a map suitable for Flutter StandardMessageCodec.
     */
    @JvmStatic
    fun payloadToMap(payload: QrPayload): Map<String, Any?> = when (payload) {
        is QrPayload.Url -> mapOf(
            "type" to payload.type.wireName,
            "url" to payload.url,
            "scheme" to payload.scheme,
            "host" to payload.host,
        )
        is QrPayload.Text -> mapOf(
            "type" to payload.type.wireName,
            "text" to payload.text,
        )
        is QrPayload.Wifi -> mapOf(
            "type" to payload.type.wireName,
            "ssid" to payload.ssid,
            "password" to payload.password,
            "encryption" to payload.encryption,
            "isHidden" to payload.isHidden,
        )
        is QrPayload.Email -> mapOf(
            "type" to payload.type.wireName,
            "address" to payload.address,
            "subject" to payload.subject,
            "body" to payload.body,
            "cc" to payload.cc,
        )
        is QrPayload.Phone -> mapOf(
            "type" to payload.type.wireName,
            "number" to payload.number,
        )
        is QrPayload.Sms -> mapOf(
            "type" to payload.type.wireName,
            "number" to payload.number,
            "message" to payload.message,
        )
        is QrPayload.Contact -> mapOf(
            "type" to payload.type.wireName,
            "fullName" to payload.fullName,
            "organization" to payload.organization,
            "title" to payload.title,
            "phones" to payload.phones,
            "emails" to payload.emails,
            "urls" to payload.urls,
            "address" to payload.address,
            "note" to payload.note,
        )
        is QrPayload.Geo -> mapOf(
            "type" to payload.type.wireName,
            "latitude" to payload.latitude,
            "longitude" to payload.longitude,
            "altitude" to payload.altitude,
            "query" to payload.query,
        )
        is QrPayload.CalendarEvent -> mapOf(
            "type" to payload.type.wireName,
            "summary" to payload.summary,
            "description" to payload.description,
            "location" to payload.location,
            "start" to payload.start,
            "end" to payload.end,
            "organizer" to payload.organizer,
        )
        is QrPayload.Unknown -> mapOf(
            "type" to payload.type.wireName,
            "raw" to payload.raw,
        )
    }

    /**
     * Converts a [QrError] into a platform-channel-compatible map.
     */
    @JvmStatic
    fun errorToMap(error: QrError): Map<String, Any?> = mapOf(
        "code" to error.code.wireName,
        "message" to error.message,
    )

    /**
     * Serializes a [QrResult] into a valid JSON string without requiring external libraries.
     */
    @JvmStatic
    fun toJson(result: QrResult): String = valueToJson(toMap(result))

    private fun valueToJson(value: Any?): String = when (value) {
        null -> "null"
        is String -> "\"${escapeJson(value)}\""
        is Boolean, is Number -> value.toString()
        is Map<*, *> -> value.entries.joinToString(
            prefix = "{",
            postfix = "}",
            separator = ",",
        ) { (k, v) -> "\"${escapeJson(k.toString())}\":${valueToJson(v)}" }
        is Iterable<*> -> value.joinToString(
            prefix = "[",
            postfix = "]",
            separator = ",",
        ) { valueToJson(it) }
        else -> "\"${escapeJson(value.toString())}\""
    }

    private fun escapeJson(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append("\\u%04x".format(ch.code))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        return sb.toString()
    }
}
