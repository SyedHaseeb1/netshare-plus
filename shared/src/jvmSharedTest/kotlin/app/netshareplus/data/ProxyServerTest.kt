package app.netshareplus.data

import app.netshareplus.data.proxy.ProxyServer
import java.io.DataInputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import kotlin.concurrent.thread
import kotlin.test.AfterTest
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.Test

class ProxyServerTest {
    private val loopback = InetAddress.getByName("127.0.0.1")
    private var targetAllowed = true
    private val proxy = ProxyServer(0, { true }, { targetAllowed }).apply { start() }

    /** Answers each connection with what it received. */
    private val echo = ServerSocket(0, 10, loopback).also { server ->
        thread(isDaemon = true) {
            while (!server.isClosed) {
                val socket = runCatching { server.accept() }.getOrNull() ?: break
                thread(isDaemon = true) {
                    val buffer = ByteArray(4096)
                    val count = socket.getInputStream().read(buffer)
                    if (count > 0) socket.getOutputStream().write(buffer, 0, count)
                    socket.close()
                }
            }
        }
    }

    @AfterTest
    fun tearDown() {
        proxy.close()
        echo.close()
    }

    private fun connect() = Socket(loopback, proxy.boundPort).apply { soTimeout = 5000 }

    private fun address(port: Int) = byteArrayOf(127, 0, 0, 1, (port shr 8).toByte(), port.toByte())

    private fun socksRequest(socket: Socket, command: Int, port: Int): ByteArray {
        val input = DataInputStream(socket.getInputStream())
        socket.getOutputStream().write(byteArrayOf(5, 1, 0))
        input.readFully(ByteArray(2))
        socket.getOutputStream().write(byteArrayOf(5, command.toByte(), 0, 1) + address(port))
        return ByteArray(10).also(input::readFully)
    }

    @Test
    fun socksConnectRelaysBothWaysAndCounts() = connect().use { socket ->
        assertEquals(0, socksRequest(socket, 1, echo.localPort)[1].toInt())
        socket.getOutputStream().write("hello".toByteArray())
        assertEquals("hello", socket.getInputStream().readBytes().decodeToString())
        val stats = proxy.clients.getValue("127.0.0.1")
        assertEquals(5, stats.uploaded.get())
        assertEquals(5, stats.downloaded.get())
    }

    @Test
    fun socksUdpRelaysDatagrams() = connect().use { socket ->
        val udpEcho = DatagramSocket(0, loopback)
        thread(isDaemon = true) {
            val packet = DatagramPacket(ByteArray(100), 100)
            udpEcho.receive(packet)
            udpEcho.send(packet)
        }
        val reply = socksRequest(socket, 3, 0)
        val relayPort = ((reply[8].toInt() and 255) shl 8) or (reply[9].toInt() and 255)
        DatagramSocket().use { client ->
            client.soTimeout = 5000
            val datagram = byteArrayOf(0, 0, 0, 1) + address(udpEcho.localPort) + "ping".toByteArray()
            client.send(DatagramPacket(datagram, datagram.size, loopback, relayPort))
            val answer = DatagramPacket(ByteArray(200), 200)
            client.receive(answer)
            assertContentEquals(datagram, answer.data.copyOf(answer.length))
        }
        udpEcho.close()
    }

    @Test
    fun httpConnectTunnels() = connect().use { socket ->
        socket.getOutputStream().write("CONNECT 127.0.0.1:${echo.localPort} HTTP/1.1\r\n\r\n".toByteArray())
        val input = socket.getInputStream()
        val status = ByteArray("HTTP/1.1 200 Connection established\r\n\r\n".length)
        DataInputStream(input).readFully(status)
        assertTrue(status.decodeToString().startsWith("HTTP/1.1 200"))
        socket.getOutputStream().write("data".toByteArray())
        assertEquals("data", input.readBytes().decodeToString())
    }

    @Test
    fun plainHttpIsRewrittenForTheServer() = connect().use { socket ->
        val url = "http://127.0.0.1:${echo.localPort}/a/b?c=1"
        socket.getOutputStream().write("GET $url HTTP/1.1\r\nHost: x\r\nProxy-Connection: keep-alive\r\n\r\n".toByteArray())
        assertEquals(
            "GET /a/b?c=1 HTTP/1.1\r\nHost: x\r\nConnection: close\r\n\r\n",
            socket.getInputStream().readBytes().decodeToString(),
        )
    }

    @Test
    fun refusesForbiddenTargets() = connect().use { socket ->
        targetAllowed = false
        assertEquals(5, socksRequest(socket, 1, echo.localPort)[1].toInt())
    }

    @Test
    fun blockedDeviceGetsNothing() = connect().use { socket ->
        proxy.block("127.0.0.1")
        connect().use { assertEquals(-1, runCatching { it.getInputStream().read() }.getOrDefault(-1)) }
    }
}
