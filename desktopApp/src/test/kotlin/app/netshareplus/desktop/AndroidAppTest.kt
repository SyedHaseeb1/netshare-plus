package app.netshareplus.desktop

import app.netshareplus.desktop.data.androidApp
import java.nio.file.Files
import java.util.zip.ZipFile
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AndroidAppTest {
    @Test
    fun carriesAnInstallableAndroidAppToHandOut() {
        val folder = Files.createTempDirectory("netshare").toFile()
        try {
            val app = assertNotNull(androidApp(folder))
            assertTrue(Regex("""netshare-plus-\d.*\.apk""").matches(app.name), app.name)
            ZipFile(app).use { assertNotNull(it.getEntry("AndroidManifest.xml")) }
        } finally {
            folder.deleteRecursively()
        }
    }
}
