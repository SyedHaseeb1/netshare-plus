package app.netshareplus.desktop

import app.netshareplus.desktop.data.Network
import kotlin.test.Test
import kotlin.test.assertEquals

class HotspotChannelTest {
    private fun on(mhz: Int) = "Interface wlan0\n\ttype managed\n\tchannel 1 ($mhz MHz), width: 40 MHz"

    @Test
    fun sharesTheChannelWhenAHotspotMayUseIt() {
        assertEquals(2412, Network.hotspotFrequency(on(2412)))
        assertEquals(5785, Network.hotspotFrequency(on(5785)))
    }

    @Test
    fun otherwiseUsesChannelSix() {
        assertEquals(2437, Network.hotspotFrequency(on(5180))) // no hotspot may start there
        assertEquals(2437, Network.hotspotFrequency("Interface wlan0\n\ttype managed")) // not joined
    }
}
