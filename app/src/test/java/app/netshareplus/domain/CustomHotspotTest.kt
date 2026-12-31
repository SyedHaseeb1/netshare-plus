package app.netshareplus.domain

import app.netshareplus.domain.model.CustomHotspot
import org.junit.Assert.assertEquals
import org.junit.Test

class CustomHotspotTest {
    @Test
    fun usesValidValues() {
        val custom = CustomHotspot("Haseeb home", "secret123")
        assertEquals("DIRECT-ns-Haseeb home", custom.ssidOr("auto"))
        assertEquals("secret123", custom.passwordOr("auto"))
    }

    @Test
    fun fallsBackWhenBlankOrInvalid() {
        for (bad in listOf(CustomHotspot(), CustomHotspot("a;b", "short"), CustomHotspot("x".repeat(23), "pässword1"))) {
            assertEquals("auto", bad.ssidOr("auto"))
            assertEquals("auto", bad.passwordOr("auto"))
        }
    }
}
