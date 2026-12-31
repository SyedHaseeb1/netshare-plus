package app.netshareplus.data

import app.netshareplus.data.proxy.InternetCheck
import app.netshareplus.data.proxy.InternetCheck.Result
import app.netshareplus.data.proxy.ProxyServer
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread
import kotlin.test.AfterTest
import kotlin.test.assertEquals
import kotlin.test.Test

class InternetCheckTest {
    private var status = "204 No Content"
    private val page = ServerSocket(0, 10, InetAddress.getByName("127.0.0.1")).also { server ->
        thread(isDaemon = true) {
            while (!server.isClosed) {
                val socket = runCatching { server.accept() }.getOrNull() ?: break
                thread(isDaemon = true) {
                    socket.use {
                        val request = it.getInputStream().bufferedReader()
                        while (!request.readLine().isNullOrEmpty()) Unit
                        it.getOutputStream().write("HTTP/1.1 $status\r\n\r\n".toByteArray())
                    }
                }
            }
        }
    }
    private val proxy = ProxyServer(0, { true }, { true }).apply { start() }
    private val check = InternetCheck(listOf("127.0.0.1" to page.localPort))

    @AfterTest
    fun tearDown() {
        proxy.close()
        page.close()
    }

    @Test
    fun onlineDirectlyAndThroughTheProxy() {
        assertEquals(Result.Online, check.direct())
        assertEquals(Result.Online, check.viaProxy("127.0.0.1", proxy.boundPort))
    }

    @Test
    fun aLoginPageIsNotInternet() {
        status = "302 Found"
        assertEquals(Result.Offline, check.direct())
        assertEquals(Result.Offline, check.viaProxy("127.0.0.1", proxy.boundPort))
    }

    @Test
    fun saysWhenTheSharingPhoneIsGone() {
        // A port nothing listens on. A just-closed proxy can still accept for a moment.
        val port = ServerSocket(0).use { it.localPort }
        assertEquals(Result.ProxyUnreachable, check.viaProxy("127.0.0.1", port))
    }
}
