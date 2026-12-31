package app.netshareplus.data.share

import app.netshareplus.util.AppLog
import android.net.wifi.WifiManager
import app.netshareplus.domain.model.ShareError
import android.annotation.SuppressLint
import android.content.Context
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pManager
import android.os.Looper
import kotlin.coroutines.resume
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine

/** The Wi-Fi network this phone creates. Other devices join it like any Wi-Fi. */
class WifiDirectGroup(private val context: Context) {
    private val manager = context.getSystemService(WifiP2pManager::class.java)
    private var channel: WifiP2pManager.Channel? = null

    /** Returns null on success. */
    @SuppressLint("MissingPermission") // the screen asks for it before calling
    suspend fun create(ssid: String, password: String, prefer5Ghz: Boolean): ShareError? {
        val manager = manager ?: return ShareError.NoWifiDirect
        val channel = channel ?: manager.initialize(context, Looper.getMainLooper(), null)
            ?: return ShareError.WifiUnavailable
        this.channel = channel

        remove(keepChannel = true) // a group left over from before would make creation fail
        delay(1_200) // creating too soon after removing fails

        val bands = if (prefer5Ghz) {
            listOf(WifiP2pConfig.GROUP_OWNER_BAND_5GHZ, WifiP2pConfig.GROUP_OWNER_BAND_AUTO)
        } else {
            listOf(WifiP2pConfig.GROUP_OWNER_BAND_2GHZ)
        }
        // One radio serves both the Wi-Fi we are on and the hotspot. On different channels it has
        // to keep hopping and the internet drops, so try our Wi-Fi's own channel first.
        val station = stationFrequency()
        val choices: List<Pair<Int?, Int?>> =
            listOfNotNull(station?.let { it to null }) + bands.map { null to it }
        AppLog.add("hotspot: our Wi-Fi is on ${station ?: "no"} MHz")
        var reason = 0
        for ((frequency, band) in choices) {
            val config = WifiP2pConfig.Builder()
                .setNetworkName(ssid)
                .setPassphrase(password)
                .apply {
                    if (frequency != null) setGroupOperatingFrequency(frequency)
                    if (band != null) setGroupOperatingBand(band)
                }
                .build()
            val result = suspendCancellableCoroutine<Int?> { continuation ->
                manager.createGroup(channel, config, object : WifiP2pManager.ActionListener {
                    override fun onSuccess() = continuation.resume(null)
                    override fun onFailure(code: Int) = continuation.resume(code)
                })
            }
            AppLog.add("hotspot: create on ${frequency?.let { "$it MHz" } ?: "band $band"}: ${result?.let { "failed $it" } ?: "ok"}")
            if (result == null) return null
            reason = result
        }
        return when (reason) {
            WifiP2pManager.P2P_UNSUPPORTED -> ShareError.NoWifiDirect
            WifiP2pManager.BUSY -> ShareError.WifiBusy
            else -> ShareError.CreateFailed
        }
    }

    /** The channel of the Wi-Fi network this phone is connected to, if any. */
    @Suppress("DEPRECATION")
    private fun stationFrequency(): Int? =
        context.applicationContext.getSystemService(WifiManager::class.java)
            ?.connectionInfo?.frequency?.takeIf { it > 0 }

    @SuppressLint("MissingPermission")
    suspend fun exists(): Boolean {
        val manager = manager ?: return false
        val current = channel ?: return false
        return suspendCancellableCoroutine { continuation ->
            manager.requestGroupInfo(current) { group -> continuation.resume(group != null) }
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun frequency(): Int? {
        val manager = manager ?: return null
        val current = channel ?: return null
        return suspendCancellableCoroutine { continuation ->
            manager.requestGroupInfo(current) { group -> continuation.resume(group?.frequency?.takeIf { it > 0 }) }
        }
    }

    fun remove(keepChannel: Boolean = false) {
        val current = channel ?: return
        manager?.removeGroup(current, null)
        if (!keepChannel) channel = null
    }
}
