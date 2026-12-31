package app.netshareplus.desktop

import app.netshareplus.desktop.data.DesktopClient
import app.netshareplus.desktop.data.DesktopSharing
import app.netshareplus.desktop.data.Settings
import app.netshareplus.domain.model.ClientState
import app.netshareplus.domain.model.Hotspot
import app.netshareplus.domain.model.ShareState
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.URI
import kotlin.system.exitProcess

/** The app's own client code, run inside the private "computer" network of tunnel-test.sh. */
fun main() {
    fun check(ok: Boolean, what: String) {
        if (!ok) {
            println("FAILED: $what")
            exitProcess(1)
        }
    }
    fun waitFor(what: String, ready: () -> Boolean) {
        repeat(200) { if (ready()) return else Thread.sleep(100) }
        check(false, what)
    }
    val client = DesktopClient(asAdmin = emptyList()) // already root in here
    client.connect(Hotspot("", "", Hotspot.AUTO_HOST, Hotspot.DEFAULT_PORT))
    waitFor("not connected: ${client.state.value}") { client.state.value is ClientState.Connected }
    val seen = URI("http://203.0.113.1/").toURL().readText()
    check(seen != "192.168.49.2", "not through the proxy")
    waitFor("no traffic counted") { client.traffic.value.totalDownloaded > 0 }
    client.disconnect()
    check(client.state.value == ClientState.Idle, "not idle")
    check(URI("http://203.0.113.1/").toURL().readText() == "192.168.49.2", "direct path not restored")
    println("app client: connected, counted data, disconnected")

    // Never a hotspot here: nmcli would reach the real computer's Wi-Fi.
    val sharing = DesktopSharing(Settings(), wantsHotspot = { false })
    sharing.start()
    waitFor("not sharing: ${sharing.state.value}") { sharing.state.value is ShareState.On }
    val at = (sharing.state.value as ShareState.On).hotspot
    check(at.host == "192.168.49.2", "shares on ${at.host}")
    val proxy = Proxy(Proxy.Type.HTTP, InetSocketAddress(at.host, at.port))
    URI("http://203.0.113.1/").toURL().openConnection(proxy).getInputStream().use { it.readBytes() }
    waitFor("no device listed") { sharing.devices.value.isNotEmpty() }
    waitFor("no site listed") { sharing.sites.value.isNotEmpty() }
    sharing.stop()
    check(runCatching { java.net.Socket(at.host, at.port).close() }.isFailure, "proxy still listening")
    println("app sharing: proxied a request, listed device and site, stopped")
    exitProcess(0)
}
