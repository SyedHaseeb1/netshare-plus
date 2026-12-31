package app.netshareplus.data.proxy

import java.io.DataInputStream
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket

/** Asks a "no content" test page, so a yes means real internet and not only a Wi-Fi link. */
class InternetCheck(private val targets: List<Pair<String, Int>> = DEFAULT_TARGETS) {

    enum class Result { Online, Offline, ProxyUnreachable }

    /** Uses this phone's own connection (through its VPN, if one is on). */
    fun direct(): Result =
        if (targets.any { (host, port) -> attempt(host, port) { it.connect(address(host, port), TIMEOUT) } }) Result.Online
        else Result.Offline

    /** Goes through the sharing phone's SOCKS5 proxy. */
    fun viaProxy(proxyHost: String, proxyPort: Int): Result {
        try {
            Socket().use { it.connect(InetSocketAddress(proxyHost, proxyPort), TIMEOUT) }
        } catch (_: IOException) {
            return Result.ProxyUnreachable
        }
        val online = targets.any { (host, port) ->
            attempt(host, port) { socket ->
                socket.connect(InetSocketAddress(proxyHost, proxyPort), TIMEOUT)
                val input = DataInputStream(socket.getInputStream())
                val output = socket.getOutputStream()
                output.write(byteArrayOf(5, 1, 0))
                input.readFully(ByteArray(2))
                val name = host.toByteArray()
                output.write(
                    byteArrayOf(5, 1, 0, 3, name.size.toByte()) + name +
                        byteArrayOf((port shr 8).toByte(), port.toByte()),
                )
                val reply = ByteArray(10).also(input::readFully)
                if (reply[1].toInt() != 0) throw IOException("proxy refused")
            }
        }
        return if (online) Result.Online else Result.Offline
    }

    private fun address(host: String, port: Int) = InetSocketAddress(host, port)

    private fun attempt(host: String, port: Int, open: (Socket) -> Unit): Boolean = try {
        Socket().use { socket ->
            socket.soTimeout = TIMEOUT
            open(socket)
            socket.getOutputStream().write(
                "GET /generate_204 HTTP/1.1\r\nHost: $host:$port\r\nConnection: close\r\n\r\n".toByteArray(),
            )
            socket.getInputStream().bufferedReader().readLine()?.split(' ')?.getOrNull(1) == "204"
        }
    } catch (_: IOException) {
        false
    }

    private companion object {
        const val TIMEOUT = 6_000
        val DEFAULT_TARGETS = listOf("connectivitycheck.gstatic.com" to 80, "cp.cloudflare.com" to 80)
    }
}
