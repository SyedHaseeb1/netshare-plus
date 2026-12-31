package app.netshareplus.data.share

import android.annotation.SuppressLint
import android.content.Context
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import app.netshareplus.domain.model.ShareError
import java.net.Inet4Address
import java.net.InterfaceAddress
import java.net.NetworkInterface
import kotlin.coroutines.resume
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Android's "local only" hotspot. Unlike Wi-Fi Direct it starts with Wi-Fi switched off,
 * but Android chooses the name and password, and they change every time.
 */
class LocalHotspot(private val context: Context) {

    sealed interface Result {
        data class Started(val ssid: String, val password: String, val address: InterfaceAddress) : Result
        data class Failed(val error: ShareError) : Result
    }

    private var reservation: WifiManager.LocalOnlyHotspotReservation? = null

    val isUp get() = reservation != null

    @SuppressLint("MissingPermission") // the screen asks for it before calling
    suspend fun start(): Result {
        val wifi = context.applicationContext.getSystemService(WifiManager::class.java)
            ?: return Result.Failed(ShareError.NoWifiDirect)
        stop()
        val before = privateAddresses()
        var error = ShareError.CreateFailed
        val started = try {
            suspendCancellableCoroutine<WifiManager.LocalOnlyHotspotReservation?> { continuation ->
                wifi.startLocalOnlyHotspot(
                    object : WifiManager.LocalOnlyHotspotCallback() {
                        override fun onStarted(value: WifiManager.LocalOnlyHotspotReservation) {
                            if (continuation.isActive) continuation.resume(value) else value.close()
                        }

                        override fun onFailed(reason: Int) {
                            if (reason == ERROR_TETHERING_DISALLOWED || reason == ERROR_INCOMPATIBLE_MODE) {
                                error = ShareError.WifiBusy
                            }
                            if (continuation.isActive) continuation.resume(null)
                        }

                        override fun onStopped() {
                            reservation = null
                        }
                    },
                    Handler(Looper.getMainLooper()),
                )
            }
        } catch (_: SecurityException) {
            null // Location is off
        } catch (_: IllegalStateException) {
            error = ShareError.WifiBusy
            null
        } ?: return Result.Failed(error)
        reservation = started

        // The hotspot's address appears a moment after it starts.
        var address: InterfaceAddress? = null
        for (attempt in 1..25) {
            address = (privateAddresses() - before.keys).values.firstOrNull()
            if (address != null) break
            delay(200)
        }
        val credentials = credentials(started)
        if (address == null || credentials == null) {
            stop()
            return Result.Failed(ShareError.CreateFailed)
        }
        return Result.Started(credentials.first, credentials.second, address)
    }

    fun stop() {
        reservation?.close()
        reservation = null
    }

    @Suppress("DEPRECATION")
    private fun credentials(value: WifiManager.LocalOnlyHotspotReservation): Pair<String, String>? {
        val (ssid, password) = if (Build.VERSION.SDK_INT >= 30) {
            value.softApConfiguration.let { it.ssid to it.passphrase }
        } else {
            value.wifiConfiguration.let { it?.SSID to it?.preSharedKey }
        }
        return if (ssid.isNullOrBlank() || password.isNullOrBlank()) null else ssid to password
    }

    /** Local IPv4 addresses by "interface/ip", leaving out mobile data and VPN links. */
    private fun privateAddresses(): Map<String, InterfaceAddress> =
        NetworkInterface.getNetworkInterfaces().asSequence()
            .filter { it.isUp && !it.isLoopback && !it.isPointToPoint }
            .flatMap { face ->
                face.interfaceAddresses.asSequence()
                    .filter { it.address is Inet4Address && it.address.isSiteLocalAddress }
                    .map { "${face.name}/${it.address.hostAddress}" to it }
            }
            .toMap()
}
