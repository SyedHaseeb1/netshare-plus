package app.netshareplus.data.proxy

import app.netshareplus.domain.model.SiteNames
import java.io.Closeable
import java.io.DataInputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/** Bytes moved for one connected device. */
class ClientStats {
    val downloaded = AtomicLong()
    val uploaded = AtomicLong()
    val connections = AtomicInteger()

    @Volatile
    var lastSeen = System.currentTimeMillis()
}

/**
 * One port that speaks both SOCKS5 (TCP and UDP, used by this app's VPN mode)
 * and HTTP proxy (used by devices that set a proxy by hand).
 *
 * Outgoing sockets are ordinary app sockets, so Android routes them through the phone's VPN.
 */
class ProxyServer(
    private val port: Int,
    private val allowClient: (InetAddress) -> Boolean,
    private val allowTarget: (InetAddress) -> Boolean,
    private val log: (String) -> Unit = {},
    private val portal: Portal? = null,
) : Closeable {
    val clients = ConcurrentHashMap<String, ClientStats>()
    val sites = SiteTracker()
    val blocked: MutableSet<String> = ConcurrentHashMap.newKeySet()

    private val pool = Executors.newCachedThreadPool()
    private val open = ConcurrentHashMap<Closeable, String>()
    private var server: ServerSocket? = null

    val boundPort get() = server?.localPort ?: port

    fun start() {
        val socket = ServerSocket()
        socket.reuseAddress = true
        socket.bind(InetSocketAddress(port))
        server = socket
        pool.execute {
            while (!socket.isClosed) {
                val client = try { socket.accept() } catch (_: IOException) { break }
                pool.execute { serve(client) }
            }
        }
    }

    fun block(ip: String) {
        blocked += ip
        open.filterValues { it == ip }.keys.forEach(::quietlyClose)
    }

    /** Cuts every relayed connection. */
    fun dropConnections() {
        // Iterate the live set: copying it with toList() can crash while connections are closing.
        for (connection in open.keys) quietlyClose(connection)
    }

    override fun close() {
        server?.let(::quietlyClose)
        dropConnections()
        pool.shutdownNow()
    }

    private fun serve(client: Socket) {
        val ip = client.inetAddress.hostAddress.orEmpty()
        if (!allowClient(client.inetAddress) || ip in blocked) {
            log("refused device $ip")
            return quietlyClose(client)
        }
        val stats = clients.getOrPut(ip) { ClientStats() }
        stats.connections.incrementAndGet()
        stats.lastSeen = System.currentTimeMillis()
        open[client] = ip
        try {
            client.soTimeout = HANDSHAKE_TIMEOUT
            client.tcpNoDelay = true
            val input = client.getInputStream()
            val first = input.read()
            if (first == SOCKS_VERSION) socks(client, DataInputStream(input), stats, ip)
            else if (first >= 0) http(client, input, first, stats, ip)
        } catch (e: IOException) {
            log("connection from $ip ended: ${e.javaClass.simpleName}") // often normal for a proxy
        } finally {
            stats.connections.decrementAndGet()
            stats.lastSeen = System.currentTimeMillis()
            open.remove(client)
            quietlyClose(client)
        }
    }

    // SOCKS5, RFC 1928. No login: the Wi-Fi password is the gate.
    private fun socks(client: Socket, input: DataInputStream, stats: ClientStats, ip: String) {
        val output = client.getOutputStream()
        input.skipFully(input.readUnsignedByte())
        output.write(byteArrayOf(5, 0))
        input.skipFully(1)
        val command = input.readUnsignedByte()
        input.skipFully(1)
        val host = input.readHost() ?: return
        val targetPort = input.readUnsignedShort()
        when (command) {
            CONNECT -> {
                val upstream = dial(host, targetPort, ip) ?: return output.write(reply(5))
                upstream.use {
                    output.write(reply(0))
                    relay(client, upstream, stats, ip, host)
                }
            }
            UDP_ASSOCIATE -> udp(client, input, stats, ip)
            else -> output.write(reply(7))
        }
    }

    private fun udp(client: Socket, control: InputStream, stats: ClientStats, ip: String) {
        val inside = DatagramSocket()
        val outside = DatagramSocket()
        val visits = ConcurrentHashMap<InetSocketAddress, SiteTracker.Visit>()
        open[inside] = ip
        open[outside] = ip
        try {
            val address = client.localAddress.address
            val head = byteArrayOf(5, 0, 0, if (address.size == 4) 1 else 4)
            client.getOutputStream().write(head + address + shortBytes(inside.localPort))
            var clientPort = 0

            pool.execute {
                val buffer = ByteArray(DATAGRAM)
                while (!inside.isClosed) {
                    try {
                        val packet = DatagramPacket(buffer, buffer.size)
                        inside.receive(packet)
                        if (packet.address != client.inetAddress) continue
                        clientPort = packet.port
                        val data = DataInputStream(buffer.inputStream(0, packet.length))
                        data.skipFully(2)
                        if (data.readUnsignedByte() != 0) continue // fragments are not supported
                        val target = InetAddress.getByName(data.readHost() ?: continue)
                        val targetPort = data.readUnsignedShort()
                        // QUIC hides the domain. Without it apps use ordinary HTTPS, which the list can name.
                        if (!allowTarget(target) || targetPort == QUIC) continue
                        val payload = data.readBytes()
                        outside.send(DatagramPacket(payload, payload.size, target, targetPort))
                        stats.uploaded.addAndGet(payload.size.toLong())
                        if (targetPort != DNS) {
                            val visit = visits.getOrPut(InetSocketAddress(target, targetPort)) {
                                sites.Visit(ip).apply { name(SiteNames.UNNAMED) }
                            }
                            visit.add(payload.size.toLong())
                        }
                    } catch (_: IOException) {
                        // Bad or unreachable packet: UDP just drops it.
                    }
                }
            }
            pool.execute {
                val buffer = ByteArray(DATAGRAM)
                while (!outside.isClosed) {
                    try {
                        val packet = DatagramPacket(buffer, buffer.size)
                        outside.receive(packet)
                        if (clientPort == 0) continue
                        val source = packet.address.address
                        val wrapped = byteArrayOf(0, 0, 0, if (source.size == 4) 1 else 4) +
                            source + shortBytes(packet.port) + buffer.copyOf(packet.length)
                        inside.send(DatagramPacket(wrapped, wrapped.size, client.inetAddress, clientPort))
                        stats.downloaded.addAndGet(packet.length.toLong())
                        visits[InetSocketAddress(packet.address, packet.port)]?.add(packet.length.toLong())
                    } catch (_: IOException) {
                        // Socket closed or the client went away.
                    }
                }
            }

            // The association lasts as long as the TCP connection that asked for it.
            client.soTimeout = 0
            while (control.read() >= 0) Unit
        } finally {
            visits.values.forEach { it.close(SiteNames.UNNAMED) }
            open.remove(inside)
            open.remove(outside)
            inside.close()
            outside.close()
        }
    }

    private fun http(client: Socket, input: InputStream, first: Int, stats: ClientStats, ip: String) {
        val lines = readHead(input, first) ?: return
        val (method, target, version) = lines.first().split(' ').takeIf { it.size == 3 } ?: return
        val output = client.getOutputStream()
        val connect = method == "CONNECT"

        // A bare path is a browser asking this server itself, not asking it to fetch something.
        if (portal != null && target.startsWith("/")) {
            val agent = lines.firstOrNull { it.startsWith("User-Agent:", true) }?.substringAfter(':').orEmpty()
            val host = client.localAddress.hostAddress.orEmpty()
            return portal.serve(method, target.substringBefore('?'), agent, host, client.localPort, output)
        }

        val uri = runCatching { URI(if (connect) "tcp://$target" else target) }.getOrNull()
        val host = uri?.host ?: return output.writeText("HTTP/1.1 400 Bad Request\r\n\r\n")
        val targetPort = if (uri.port > 0) uri.port else 80
        val upstream = dial(host, targetPort, ip) ?: return output.writeText("HTTP/1.1 502 Bad Gateway\r\n\r\n")

        upstream.use {
            if (connect) {
                output.writeText("HTTP/1.1 200 Connection established\r\n\r\n")
            } else {
                val path = (uri.rawPath?.ifEmpty { "/" } ?: "/") + (uri.rawQuery?.let { "?$it" } ?: "")
                val headers = lines.drop(1).filterNot {
                    it.startsWith("Proxy-", true) || it.startsWith("Connection:", true)
                }
                // One request per connection keeps the next request from reaching the wrong server.
                val request = (listOf("$method $path $version") + headers + "Connection: close")
                    .joinToString("\r\n", postfix = "\r\n\r\n")
                upstream.getOutputStream().writeText(request)
                stats.uploaded.addAndGet(request.length.toLong())
            }
            relay(client, upstream, stats, ip, host)
        }
    }

    private fun readHead(input: InputStream, first: Int): List<String>? {
        val head = StringBuilder().append(first.toChar())
        while (!head.endsWith("\r\n\r\n")) {
            val next = input.read()
            if (next < 0 || head.length > MAX_HEAD) return null
            head.append(next.toChar())
        }
        return head.toString().trimEnd().split("\r\n")
    }

    private fun dial(host: String, port: Int, ip: String): Socket? {
        return try {
            // Try each address, so a host with an unreachable IPv6 address still works.
            InetAddress.getAllByName(host).filter(allowTarget).firstNotNullOfOrNull { address ->
                val socket = Socket()
                try {
                    socket.connect(InetSocketAddress(address, port), CONNECT_TIMEOUT)
                    socket.tcpNoDelay = true
                    open[socket] = ip
                    socket
                } catch (e: IOException) {
                    log("cannot reach a server: ${e.javaClass.simpleName}")
                    socket.close()
                    null
                }
            }
        } catch (e: IOException) {
            log("cannot look up a name: ${e.javaClass.simpleName}")
            null
        }
    }

    private fun relay(client: Socket, upstream: Socket, stats: ClientStats, ip: String, target: String) {
        client.soTimeout = 0
        val visit = sites.Visit(ip)
        if (!SiteNames.isAddress(target)) visit.name(target.lowercase())
        var head = ByteArray(0)
        var sniffing = !visit.named
        val upload = pool.submit {
            copy(client, upstream) { buffer, count ->
                stats.uploaded.addAndGet(count.toLong())
                visit.add(count.toLong())
                if (sniffing) {
                    head += buffer.copyOf(count)
                    val result = HostSniffer.sniff(head)
                    if (result != HostSniffer.Result.NeedMore) {
                        visit.name((result as? HostSniffer.Result.Found)?.host ?: target)
                        sniffing = false
                        head = ByteArray(0)
                    }
                }
            }
        }
        try {
            copy(upstream, client) { _, count ->
                stats.downloaded.addAndGet(count.toLong())
                visit.add(count.toLong())
            }
            runCatching { upload.get() }
        } finally {
            visit.close(target)
            open.remove(upstream)
        }
    }

    /** Sends everything on first, then reports it, so nothing is ever held back. */
    private fun copy(from: Socket, to: Socket, moved: (ByteArray, Int) -> Unit) {
        try {
            val buffer = ByteArray(BUFFER)
            val input = from.getInputStream()
            val output = to.getOutputStream()
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                output.write(buffer, 0, count)
                moved(buffer, count)
            }
            to.shutdownOutput() // pass the end of stream on, and keep the other direction open
        } catch (_: IOException) {
            quietlyClose(from)
            quietlyClose(to)
        }
    }

    private fun DataInputStream.readHost(): String? = when (readUnsignedByte()) {
        1 -> InetAddress.getByAddress(ByteArray(4).also(::readFully)).hostAddress
        3 -> String(ByteArray(readUnsignedByte()).also(::readFully))
        4 -> InetAddress.getByAddress(ByteArray(16).also(::readFully)).hostAddress
        else -> null
    }

    private fun DataInputStream.skipFully(count: Int) = readFully(ByteArray(count))

    private fun reply(code: Int) = byteArrayOf(5, code.toByte(), 0, 1, 0, 0, 0, 0, 0, 0)

    private fun shortBytes(value: Int) = byteArrayOf((value shr 8).toByte(), value.toByte())

    private fun OutputStream.writeText(text: String) = write(text.toByteArray(Charsets.ISO_8859_1))

    private fun quietlyClose(target: Closeable) {
        runCatching { target.close() }
    }

    private companion object {
        const val SOCKS_VERSION = 5
        const val CONNECT = 1
        const val DNS = 53
        const val QUIC = 443
        const val UDP_ASSOCIATE = 3
        const val BUFFER = 32 * 1024
        const val DATAGRAM = 65_535
        const val MAX_HEAD = 32 * 1024
        const val HANDSHAKE_TIMEOUT = 15_000
        const val CONNECT_TIMEOUT = 10_000
    }
}
