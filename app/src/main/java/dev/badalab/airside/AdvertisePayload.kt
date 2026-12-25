package dev.badalab.airside

/**
 * Encodes Nearby Connections advertising endpointInfo strictly within Play Services'
 * 131-byte UTF-8 limit (using a 124-byte safety cap).
 */
object AdvertisePayload {
    const val MAX_UTF8_BYTES = 124

    fun encode(
        roomName: String,
        hostNick: String,
        hasPassword: Boolean,
        roomId: String,
        hostEpoch: Int,
    ): String {
        val shortRid = roomId.replace("-", "").take(8)
        var room = roomName.trim().ifEmpty { "Airside" }
        var nick = hostNick.trim().ifEmpty { "host" }

        fun build(r: String, n: String): String =
            "{\"room\":\"${escapeJson(r)}\",\"nick\":\"${escapeJson(n)}\",\"pw\":$hasPassword,\"rid\":\"${escapeJson(shortRid)}\",\"ep\":$hostEpoch}"

        var encoded = build(room, nick)
        while (encoded.toByteArray(Charsets.UTF_8).size > MAX_UTF8_BYTES) {
            if (room.length >= nick.length && room.length > 2) {
                room = dropLastCodePoint(room)
            } else if (nick.length > 2) {
                nick = dropLastCodePoint(nick)
            } else {
                break
            }
            encoded = build(room, nick)
        }
        return encoded
    }

    private fun dropLastCodePoint(s: String): String {
        if (s.isEmpty()) return s
        val lastIdx = s.length - 1
        return if (lastIdx > 0 && Character.isLowSurrogate(s[lastIdx]) && Character.isHighSurrogate(s[lastIdx - 1])) {
            s.substring(0, lastIdx - 1)
        } else {
            s.substring(0, lastIdx)
        }
    }

    private fun escapeJson(s: String): String {
        val sb = StringBuilder(s.length)
        for (ch in s) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (ch.code < 0x20) sb.append("\\u%04x".format(ch.code)) else sb.append(ch)
            }
        }
        return sb.toString()
    }
}
