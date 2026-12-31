package app.netshareplus.presentation.helpers

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import app.netshareplus.util.AppLog

/** True once Android may not put the app to sleep while the screen is off. */
fun Context.mayRunInBackground(): Boolean =
    getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(packageName) != false

/** Shows Android's own "allow in background" question. */
@SuppressLint("BatteryLife")
fun Context.askToRunInBackground() {
    AppLog.add("battery: asking to run in background")
    val request = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName"))
    // MIUI answers Android's question with a chooser of its own pages, so open the right one.
    val miui = Intent()
        .setComponent(ComponentName("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsConfigActivity"))
        .putExtra("package_name", packageName)
        .putExtra("package_label", applicationInfo.loadLabel(packageManager).toString())
    runCatching { startActivity(if (isXiaomi) miui else request) }
        .recoverCatching { startActivity(request) }.onFailure { AppLog.add("battery: could not ask, ${it.javaClass.simpleName}") }
}

val isXiaomi get() = Build.MANUFACTURER.equals("Xiaomi", ignoreCase = true)

/** MIUI has its own "Autostart" switch that no permission covers. */
fun Context.openAutostartSettings() {
    val miui = Intent().setComponent(
        ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
    )
    val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
    runCatching { startActivity(miui) }.onFailure { runCatching { startActivity(details) } }
}
