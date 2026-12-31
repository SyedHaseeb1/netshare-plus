package app.netshareplus.desktop

import app.netshareplus.desktop.data.Network
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NetworkTest {
    @Test
    fun readsGateways() {
        val routes = """
            default via 192.168.2.1 dev enp0s31f6 proto dhcp metric 100
            default via 192.168.49.1 dev wlan0 proto dhcp metric 600
            172.17.0.0/16 dev docker0 proto kernel scope link src 172.17.0.1
        """.trimIndent()
        assertEquals(listOf("192.168.2.1", "192.168.49.1"), Network.gateways(routes))
    }

    @Test
    fun readsTheCardUsedForTheInternet() {
        val route = "1.1.1.1 via 192.168.2.1 dev wlan0 src 192.168.3.96 uid 1000"
        assertEquals("wlan0" to "192.168.3.96", Network.uplink(route))
        assertNull(Network.uplink("RTNETLINK answers: Network is unreachable"))
    }

    @Test
    fun readsTheInterfaceAddress() {
        val line = "3: wlan0    inet 10.42.0.1/24 brd 10.42.0.255 scope global noprefixroute wlan0"
        assertEquals("10.42.0.1" to 24, Network.address(line))
        assertNull(Network.address(""))
    }

    @Test
    fun findsTheWifiCardAndNotTheP2pDevice() {
        val devices = "p2p-dev-wlan0:wifi-p2p:disconnected\nwlan0:wifi:connected\nlo:loopback:connected"
        assertEquals("wlan0", Network.wifiDevice(devices))
        assertNull(Network.wifiDevice("eth0:ethernet:connected"))
    }

    @Test
    fun acceptsOnlyPlainAddressesAndPorts() {
        assertEquals("192.168.49.1", Network.ipv4(" 192.168.49.1 "))
        listOf("", "phone", "1.2.3", "1.2.3.256", "1.2.3.4; rm -rf /").forEach { assertNull(Network.ipv4(it), it) }
    }
}
