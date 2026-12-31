package app.netshareplus.util

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Connection events, for finding problems afterwards. Kept in a file, because logcat
 * forgets quickly. Never write site names, addresses visited or passwords here.
 *
 * On Android read it with: adb shell run-as app.netshareplus cat files/netshare.log
 */
object AppLog {
    private const val LIMIT = 512 * 1024

    private val writer = Executors.newSingleThreadExecutor { Thread(it, "netshare-log").apply { isDaemon = true } }
    private var file: File? = null
    private var console: (String) -> Unit = ::println

    /** [console] is where each line also goes, such as logcat. */
    fun init(directory: File, console: (String) -> Unit = ::println) {
        file = File(directory, "netshare.log")
        this.console = console
    }

    fun add(message: String) {
        console(message)
        val target = file ?: return
        val time = System.currentTimeMillis()
        writer.execute {
            runCatching {
                if (target.length() > LIMIT) target.renameTo(File(target.path + ".old"))
                val stamp = SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US).format(Date(time))
                target.appendText("$stamp $message\n")
            }
        }
    }

    /** Waits until everything added so far is in the file. */
    fun flush() {
        writer.submit {}.get()
    }
}
