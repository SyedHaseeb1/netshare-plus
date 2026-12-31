package app.netshareplus.util

import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppLogTest {
    @Test
    fun writesToFileAndConsole() {
        val directory = createTempDirectory().toFile()
        val seen = mutableListOf<String>()
        AppLog.init(directory) { seen += it }
        AppLog.add("sharing: on")
        AppLog.flush()
        assertEquals(listOf("sharing: on"), seen)
        assertTrue(File(directory, "netshare.log").readText().endsWith(" sharing: on\n"))
    }
}
