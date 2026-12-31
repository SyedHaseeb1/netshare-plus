package app.netshareplus.domain

import app.netshareplus.domain.model.Hotspot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HotspotTypedTest {
    @Test
    fun typedDetailsTravelToTheService() {
        val typed = Hotspot.typed(" DIRECT-ns-ab12 ", "secret123")!!
        assertEquals("DIRECT-ns-ab12", typed.ssid)
        assertEquals(typed, Hotspot.fromQrText(typed.toQrText()))
        assertNull(Hotspot.typed("", "secret123"))
        assertNull(Hotspot.typed("name", "short"))
    }
}
