package app.netshareplus.data

import app.netshareplus.data.proxy.Portal
import app.netshareplus.data.proxy.ProxyServer
import app.netshareplus.data.proxy.isNetShareHost
import java.io.File
import java.net.ServerSocket
import java.net.Socket
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PortalTest {
    private val content = ByteArray(200_000) { (it % 251).toByte() }
    private val app = File.createTempFile("netshare", ".apk").apply { writeBytes(content); deleteOnExit() }
    private val servers = mutableListOf<ProxyServer>()

    @AfterTest
    fun close() = servers.forEach { it.close() }

    private fun server(portal: Portal, allow: Boolean = true) =
        ProxyServer(0, allowClient = { allow }, allowTarget = { true }, portal = portal)
            .also { it.start(); servers += it }

    private fun get(server: ProxyServer, path: String, agent: String = "", method: String = "GET"): ByteArray =
        Socket("127.0.0.1", server.boundPort).use {
            it.soTimeout = 5000
            it.getOutputStream().write("$method $path HTTP/1.1\r\nHost: x\r\nUser-Agent: $agent\r\n\r\n".toByteArray())
            it.getInputStream().readBytes()
        }

    private fun page(server: ProxyServer, agent: String, path: String = "/") = get(server, path, agent).decodeToString()

    @Test
    fun offersTheAppToAndroid() {
        val server = server(Portal(app))
        val page = page(server, "Mozilla/5.0 (Linux; Android 14) Mobile")
        assertTrue(page.startsWith("HTTP/1.1 200"))
        assertTrue("href=\"/netshare.apk\"" in page)
        assertTrue("127.0.0.1" in page && "${server.boundPort}" in page)
    }

    @Test
    fun tellsOtherDevicesHowToSetTheProxy() {
        val server = server(Portal(app))
        val agents = mapOf(
            "Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X)" to "iPhone or iPad",
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64)" to "Windows",
            "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7)" to "Mac",
            "Mozilla/5.0 (X11; Linux x86_64)" to "Linux",
            "curl/8" to "your device",
        )
        for ((agent, name) in agents) {
            val page = page(server, agent, "/generate_204")
            assertTrue("<h2>Set up $name</h2>" in page, "$agent should get steps for $name")
            assertTrue("/netshare.apk" !in page)
        }
    }

    @Test
    fun sendsTheWholeAppFile() {
        val response = get(server(Portal(app)), "/netshare.apk")
        val head = response.decodeToString().substringBefore("\r\n\r\n")
        assertTrue("Content-Type: application/vnd.android.package-archive" in head)
        assertTrue("Content-Length: ${content.size}" in head)
        assertTrue("filename=\"${app.name}\"" in head)
        assertContentEquals(content, response.copyOfRange(head.length + 4, response.size))
    }

    @Test
    fun namesTheDownloadAsAsked() {
        val response = get(server(Portal(app, "netshare-plus-1.2.apk")), "/netshare.apk").decodeToString()
        assertTrue("filename=\"netshare-plus-1.2.apk\"" in response)
    }

    @Test
    fun offersNoDownloadWithoutAnApp() {
        val server = server(Portal())
        assertTrue("/netshare.apk" !in page(server, "Android"))
        assertTrue(page(server, "Android", "/netshare.apk").contains("Content-Type: text/html"))
    }

    @Test
    fun isRecognisedAsANetShareHost() {
        assertTrue(isNetShareHost("127.0.0.1", server(Portal()).boundPort))
    }

    @Test
    fun otherServersAreNotMistakenForAHost() {
        val plain = ProxyServer(0, { true }, { true }).also { it.start(); servers += it }
        assertFalse(isNetShareHost("127.0.0.1", plain.boundPort))
        val closed = ServerSocket(0).use { it.localPort }
        assertFalse(isNetShareHost("127.0.0.1", closed))
    }

    @Test
    fun refusesDevicesThatAreNotAllowed() {
        val server = server(Portal(app), allow = false)
        assertTrue(runCatching { get(server, "/netshare.apk") }.getOrDefault(ByteArray(0)).isEmpty())
    }
}
