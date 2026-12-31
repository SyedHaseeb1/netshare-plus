package app.netshareplus.desktop.data

/** Small commands of the operating system, and reading what they print. */
object Network {
    class Output(val code: Int, val text: String)

    fun run(vararg command: String): Output = try {
        val process = ProcessBuilder(*command).redirectErrorStream(true).start()
        val text = process.inputStream.bufferedReader().readText()
        Output(process.waitFor(), text)
    } catch (e: java.io.IOException) {
        Output(127, e.message.orEmpty())
    }

    fun listens(host: String, port: Int): Boolean = runCatching {
        java.net.Socket().use { it.connect(java.net.InetSocketAddress(host, port), 3_000) }
    }.isSuccess

    /** The card and own address used to reach the internet, from `ip -4 route get`. */
    fun uplink(route: String = run("ip", "-4", "route", "get", "1.1.1.1").text): Pair<String, String>? {
        val device = Regex("""\bdev (\S+)""").find(route)?.groupValues?.get(1) ?: return null
        val own = Regex("""\bsrc (\S+)""").find(route)?.groupValues?.get(1) ?: return null
        return device to own
    }

    /** Routers of every connected network, from `ip -4 route show default`. */
    fun gateways(routes: String = run("ip", "-4", "route", "show", "default").text): List<String> =
        Regex("""^default via (\S+)""", RegexOption.MULTILINE).findAll(routes).map { it.groupValues[1] }.distinct().toList()

    /** Address and prefix length, from a line of `ip -4 -o addr show`. */
    fun address(line: String): Pair<String, Int>? =
        Regex("""\binet (\S+)/(\d+)""").find(line)?.let { it.groupValues[1] to it.groupValues[2].toInt() }

    fun addressOf(device: String) = address(run("ip", "-4", "-o", "addr", "show", "dev", device).text)

    /** The Wi-Fi card, from `nmcli -t -f DEVICE,TYPE,STATE device`. */
    fun wifiDevice(devices: String = run("nmcli", "-t", "-f", "DEVICE,TYPE,STATE", "device").text): String? =
        devices.lines().map { it.split(':') }.firstOrNull { it.getOrNull(1) == "wifi" }?.first()

    /**
     * The hotspot shares the radio with the computer's own Wi-Fi. It uses the same channel where a
     * hotspot may (2.4 GHz and 5.7 GHz), otherwise channel 6.
     */
    fun hotspotFrequency(info: String): Int {
        val own = Regex("""\((\d+) MHz\)""").find(info)?.groupValues?.get(1)?.toInt()
        return own?.takeIf { it in 2412..2472 || it in 5745..5825 } ?: 2437
    }

    /** The address if it is a plain IPv4 one. It is handed to a root script, so nothing else passes. */
    fun ipv4(text: String): String? = text.trim().takeIf { candidate ->
        val parts = candidate.split('.')
        parts.size == 4 && parts.all { part -> part.length in 1..3 && part.all(Char::isDigit) && part.toInt() <= 255 }
    }
}
