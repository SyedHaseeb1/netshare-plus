package app.netshareplus.util

import kotlin.test.Test
import kotlin.test.assertEquals

class FormattersTest {
    @Test
    fun sizes() {
        mapOf(
            0L to "0 B", 999L to "999 B", 1_000L to "1.0 KB", 1_250_000L to "1.3 MB",
            99_960_000L to "100.0 MB", 150_000_000L to "150 MB", 1_200_000_000L to "1.2 GB",
        ).forEach { (bytes, text) -> assertEquals(text, bytes.toReadableSize()) }
        assertEquals("1.0 KB/s", 1_000L.toReadableSpeed())
    }
}
