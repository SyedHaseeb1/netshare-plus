package app.netshareplus.data.share

import app.netshareplus.util.AppLog
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.cancel
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineScope
import app.netshareplus.util.toReadableSpeed
import app.netshareplus.util.toReadableSize
import app.netshareplus.domain.model.ShareState
import app.netshareplus.domain.model.InternetStatus
import android.app.NotificationManager
import android.app.Notification
import app.netshareplus.R
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.IBinder
import android.os.PowerManager
import app.netshareplus.domain.repository.SharingRepository
import app.netshareplus.util.ongoingNotification
import org.koin.android.ext.android.inject

/** Keeps the phone sharing while the app is in the background or the screen is off. */
class ShareService : Service() {
    private val sharing by inject<SharingRepository>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var notifier: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            sharing.stop()
            return START_NOT_STICKY
        }
        startForeground(NOTIFICATION_ID, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
        notifier?.cancel()
        notifier = scope.launch {
            combine(sharing.state, sharing.devices, sharing.traffic) { state, _, _ -> state }.collect { state ->
                // The service stops itself. Stopping it from outside before startForeground() crashes the app.
                if (state is ShareState.Off || state is ShareState.Failed) stopSelf()
                if (state !is ShareState.On) return@collect
                getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification())
            }
        }
        if (wakeLock == null) {
            wakeLock = getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "netshare:share")
                .apply { acquire() }
            @Suppress("DEPRECATION")
            wifiLock = (applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager)
                .createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "netshare:share")
                .apply { acquire() }
        }
        return START_NOT_STICKY
    }

    private fun notification(): Notification {
        val devices = sharing.devices.value.count { it.online }
        val traffic = sharing.traffic.value
        val on = sharing.state.value as? ShareState.On
        return ongoingNotification(
            getString(
                when {
                    on?.networkUp == false -> R.string.notification_paused
                    on?.internet == InternetStatus.Offline -> R.string.no_internet_here
                    else -> R.string.notification_sharing
                },
            ),
            getString(
                R.string.notification_share_stats,
                resources.getQuantityString(R.plurals.devices_active, devices, devices),
                traffic.downloadBytesPerSecond.toReadableSpeed(),
                traffic.uploadBytesPerSecond.toReadableSpeed(),
                (traffic.totalDownloaded + traffic.totalUploaded).toReadableSize(),
            ),
            getString(R.string.stop_sharing),
            ACTION_STOP,
        )
    }

    override fun onDestroy() {
        AppLog.add("sharing: service ended")
        scope.cancel()
        wakeLock?.release()
        wifiLock?.release()
    }

    companion object {
        private const val NOTIFICATION_ID = 1
        const val ACTION_STOP = "app.netshareplus.STOP_SHARING"
    }
}
