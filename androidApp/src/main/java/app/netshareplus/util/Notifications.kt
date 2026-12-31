package app.netshareplus.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.graphics.drawable.Icon
import app.netshareplus.R

/**
 * The ongoing notification of a running service. Show it again with the same id to update it.
 * [stopAction] is sent back to this service when the button is tapped.
 */
fun Service.ongoingNotification(title: String, text: String, stopLabel: String, stopAction: String): Notification {
    val manager = getSystemService(NotificationManager::class.java)
    manager.createNotificationChannel(
        NotificationChannel("running", getString(R.string.notification_channel), NotificationManager.IMPORTANCE_LOW),
    )
    // Same intent as the home screen icon, so a tap brings the open app forward instead of adding a screen.
    val open = Intent(packageManager.getLaunchIntentForPackage(packageName)).setPackage(null)
        .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    val stop = PendingIntent.getService(this, 0, Intent(this, javaClass).setAction(stopAction), PendingIntent.FLAG_IMMUTABLE)
    return Notification.Builder(this, "running")
        .setSmallIcon(R.drawable.ic_power)
        .setContentTitle(title)
        .setContentText(text)
        .setStyle(Notification.BigTextStyle().bigText(text))
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setForegroundServiceBehavior31()
        .setContentIntent(PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE))
        .addAction(Notification.Action.Builder(Icon.createWithResource(this, R.drawable.ic_power), stopLabel, stop).build())
        .build()
}

/** Android 12 may otherwise wait ten seconds before showing it. */
private fun Notification.Builder.setForegroundServiceBehavior31() = apply {
    if (android.os.Build.VERSION.SDK_INT >= 31) setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
}
