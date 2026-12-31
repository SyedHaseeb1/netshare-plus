package app.netshareplus.domain

import app.netshareplus.domain.model.Hotspot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HotspotTest {
    @Test
    fun qrTextRoundTrips() {
        val hotspot = Hotspot("DIRECT-ns-a;b", """p:ss\w,rd"1""", "192.168.49.1", 8282)
        assertEquals(hotspot, Hotspot.fromQrText(hotspot.toQrText()))
    }

    @Test
    fun rejectsOtherQrCodes() {
        assertNull(Hotspot.fromQrText("https://example.com"))
        assertNull(Hotspot.fromQrText("WIFI:T:WPA;S:home;P:password123;;"))
        assertNull(Hotspot.fromQrText("WIFI:S:a;P:password123;X-NSP:host\\:99999;;"))
    }
}
