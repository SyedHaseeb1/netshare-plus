package app.netshareplus.data.proxy

import java.io.IOException
import java.net.InetSocketAddress
import javax.net.SocketFactory

/** Asked of a Wi-Fi's router; only a NetShare+ host answers it with [HOST_ID]. */
internal const val HOST_ID_PATH = "/netshare.id"
internal const val HOST_ID = "NetSharePlus"

private const val TIMEOUT = 2_000

/** True when [host] is sharing with NetShare+. [sockets] decides which network the question goes over. */
fun isNetShareHost(host: String, port: Int, sockets: SocketFactory = SocketFactory.getDefault()): Boolean = try {
    sockets.createSocket().use {
        it.connect(InetSocketAddress(host, port), TIMEOUT)
        it.soTimeout = TIMEOUT
        it.getOutputStream().write("GET $HOST_ID_PATH HTTP/1.1\r\nHost: $host\r\n\r\n".toByteArray())
        val buffer = ByteArray(1024)
        var length = 0
        while (length < buffer.size) {
            val read = it.getInputStream().read(buffer, length, buffer.size - length)
            if (read < 0) break
            length += read
        }
        val reply = buffer.decodeToString(0, length)
        reply.startsWith("HTTP/1.1 200") && reply.substringAfter("\r\n\r\n") == HOST_ID
    }
} catch (_: IOException) {
    false
}
