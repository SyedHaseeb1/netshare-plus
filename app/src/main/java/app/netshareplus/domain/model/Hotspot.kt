package app.netshareplus.domain.model

/** What the other device needs to connect. Travels inside the QR code. */
data class Hotspot(val ssid: String, val password: String, val host: String, val port: Int) {

    /** Standard Wi-Fi QR text, so any camera can join, plus one extra field for this app. */
    fun toQrText() = "WIFI:T:WPA;S:${escape(ssid)};P:${escape(password)};X-NSP:${escape("$host:$port")};;"

    companion object {
        /** Used when typed by hand: the address is read from the network after joining. */
        const val AUTO_HOST = "auto"
        const val DEFAULT_PORT = 8282

        fun typed(ssid: String, password: String): Hotspot? =
            if (ssid.isBlank() || password.length !in 8..63) null
            else Hotspot(ssid.trim(), password, AUTO_HOST, DEFAULT_PORT)

        fun fromQrText(text: String): Hotspot? {
            if (!text.startsWith("WIFI:")) return null
            val fields = mutableMapOf<String, String>()
            val current = StringBuilder()
            var escaped = false
            for (char in text.removePrefix("WIFI:")) {
                when {
                    escaped -> { current.append(char); escaped = false }
                    char == '\\' -> escaped = true
                    char == ';' -> {
                        val field = current.toString()
                        if (':' in field) fields[field.substringBefore(':')] = field.substringAfter(':')
                        current.clear()
                    }
                    else -> current.append(char)
                }
            }
            val address = fields["X-NSP"] ?: return null
            val port = address.substringAfterLast(':').toIntOrNull()?.takeIf { it in 1..65535 } ?: return null
            val host = address.substringBeforeLast(':').takeIf { it.isNotBlank() } ?: return null
            val ssid = fields["S"]?.takeIf { it.isNotBlank() } ?: return null
            val password = fields["P"]?.takeIf { it.length in 8..63 } ?: return null
            return Hotspot(ssid, password, host, port)
        }

        private fun escape(value: String) = value.replace(Regex("""([\\;,:"])"""), """\\$1""")
    }
}
