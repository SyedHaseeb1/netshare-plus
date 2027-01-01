package app.netshareplus.desktop

import app.netshareplus.data.proxy.Portal
import app.netshareplus.data.proxy.ProxyServer
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread

/** Stands in for the sharing phone in tunnel-test.sh: the real proxy, and a web server behind it. */
fun main() {
    ProxyServer(8282, { true }, { true }, portal = Portal()).start()
    val server = ServerSocket(80, 50, InetAddress.getByName("203.0.113.1"))
    println("phone ready")
    while (true) {
        val socket = server.accept()
        thread {
            socket.use {
                val input = it.getInputStream().bufferedReader()
                while (!input.readLine().isNullOrEmpty()) Unit
                // Says who asked, which shows whether the request came through the proxy.
                val body = it.inetAddress.hostAddress
                it.getOutputStream().write("HTTP/1.1 200 OK\r\nContent-Length: ${body.length}\r\n\r\n$body".toByteArray())
            }
        }
    }
}
