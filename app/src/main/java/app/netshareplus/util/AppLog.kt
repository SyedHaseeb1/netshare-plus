package app.netshareplus.util

import android.content.Context
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Connection events, for finding problems afterwards. Also kept in a file, because logcat
 * forgets quickly. Never write site names, addresses visited or passwords here.
 *
 * Read it with: adb shell run-as app.netshareplus cat files/netshare.log
 */
object AppLog {
    private const val TAG = "NetShare"
    private const val LIMIT = 512 * 1024

    private val writer = Executors.newSingleThreadExecutor()
    private var file: File? = null

    fun init(context: Context) {
        file = File(context.filesDir, "netshare.log")
    }

    fun add(message: String) {
        Log.i(TAG, message)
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
}
