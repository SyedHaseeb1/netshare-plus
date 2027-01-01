package app.netshareplus.data.client

import java.net.Inet4Address
import android.net.wifi.WifiManager
import app.netshareplus.data.ConnectionReader
import app.netshareplus.domain.model.LinkInfo
import app.netshareplus.util.AppLog
import kotlinx.coroutines.flow.combine
import app.netshareplus.util.toReadableSpeed
import app.netshareplus.util.toReadableSize
import app.netshareplus.domain.model.Traffic
import android.app.NotificationManager
import android.app.Notification
import kotlinx.coroutines.delay
import app.netshareplus.domain.model.InternetStatus
import app.netshareplus.data.proxy.InternetCheck
import app.netshareplus.R
import app.netshareplus.domain.model.ClientError
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.VpnService
import android.net.wifi.WifiNetworkSpecifier
import android.os.Build
import android.os.ParcelFileDescriptor
import app.netshareplus.domain.model.ClientState
import app.netshareplus.domain.model.ConnectStep
import app.netshareplus.domain.model.Hotspot
import app.netshareplus.util.ongoingNotification
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject

/** VPN mode on the receiving phone: joins the hotspot and sends all traffic to the sharing phone. */
class TunnelVpnService : VpnService() {
    private val client by inject<AndroidClientRepository>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val connectivity by lazy { getSystemService(ConnectivityManager::class.java) }
    private var callback: ConnectivityManager.NetworkCallback? = null
    private var tunnel: TunnelNative? = null
    private var vpn: ParcelFileDescriptor? = null
    private var job: Job? = null
    private var retry: Job? = null
    private var linkUp = true

    @Volatile
    private var link: LinkInfo? = null
    private var notifier: Job? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Already on the host's Wi-Fi: there is no name or password, only where the host is.
        val current = intent?.getStringExtra(EXTRA_HOST)?.let { Hotspot("", "", it, Hotspot.DEFAULT_PORT) }
        val hotspot = current ?: intent?.getStringExtra(EXTRA_QR)?.let(Hotspot::fromQrText)
        if (intent?.action == ACTION_STOP || hotspot == null) {
            finish(ClientState.Idle)
            return START_NOT_STICKY
        }
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED else 0
        startForeground(NOTIFICATION_ID, notification(ClientState.Connecting(ConnectStep.JoiningWifi)), type)
        join(hotspot)
        watchForNotification()
        return START_NOT_STICKY
    }

    /** Keeps the notification in step with the connection and its speed. */
    private fun watchForNotification() {
        notifier?.cancel()
        notifier = scope.launch {
            combine(client.state, client.traffic, ::Pair).collect { (state, traffic) ->
                if (state !is ClientState.Connecting && state !is ClientState.Connected) return@collect
                getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification(state, traffic))
            }
        }
    }

    private fun notification(state: ClientState, traffic: Traffic = Traffic()): Notification {
        val connected = state as? ClientState.Connected
        val title = getString(
            when (connected?.internet) {
                null -> R.string.connecting
                InternetStatus.Checking -> R.string.internet_checking
                InternetStatus.Online -> R.string.notification_online
                InternetStatus.Offline -> if (connected.linkUp) R.string.no_internet else R.string.reconnecting
            },
        )
        val text = if (connected == null) getString(R.string.notification_vpn_starting) else getString(
            R.string.notification_vpn_stats,
            traffic.downloadBytesPerSecond.toReadableSpeed(),
            traffic.uploadBytesPerSecond.toReadableSpeed(),
            (traffic.totalDownloaded + traffic.totalUploaded).toReadableSize(),
        )
        return ongoingNotification(title, text, getString(R.string.disconnect), ACTION_STOP)
    }

    private fun join(hotspot: Hotspot) {
        release()
        if (applicationContext.getSystemService(WifiManager::class.java)?.isWifiEnabled == false) {
            return finish(ClientState.Failed(ClientError.WifiOff))
        }
        AppLog.add("client: joining the hotspot")
        client.update(ClientState.Connecting(ConnectStep.JoiningWifi))
        requestWifi(hotspot)
    }

    private fun requestWifi(hotspot: Hotspot) {
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .removeCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .apply {
                // Without a name, the Wi-Fi the phone is already on is used.
                if (hotspot.ssid.isNotEmpty()) setNetworkSpecifier(
                    WifiNetworkSpecifier.Builder().setSsid(hotspot.ssid).setWpa2Passphrase(hotspot.password).build(),
                )
            }
            .build()
        val networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                AppLog.add("client: Wi-Fi available")
                linkUp = true
                if (tunnel == null) {
                    job?.cancel()
                    job = scope.launch { start(hotspot, network) }
                } else {
                    // Back again: point the running tunnel at the new network.
                    connectivity.bindProcessToNetwork(network)
                    setUnderlyingNetworks(arrayOf(network))
                }
            }

            override fun onUnavailable() {
                AppLog.add("client: Wi-Fi unavailable")
                if (tunnel == null) finish(ClientState.Failed(ClientError.JoinFailed)) else rejoin(hotspot)
            }

            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                link = ConnectionReader.of(capabilities)
            }

            override fun onLost(network: Network) {
                AppLog.add("client: Wi-Fi lost")
                when {
                    tunnel == null -> finish(ClientState.Failed(ClientError.WifiLost))
                    // The user left that Wi-Fi; the next one may be any network, so stop here.
                    hotspot.ssid.isEmpty() -> finish(ClientState.Idle)
                    else -> rejoin(hotspot)
                }
            }
        }
        callback = networkCallback
        connectivity.requestNetwork(request, networkCallback, 30_000)
    }

    /** Once connected, only the user ends it. VPN mode stays on while the Wi-Fi is looked for again. */
    private fun rejoin(hotspot: Hotspot) {
        linkUp = false
        (client.state.value as? ClientState.Connected)?.let {
            client.update(it.copy(internet = InternetStatus.Offline, linkUp = false))
        }
        callback?.let { runCatching { connectivity.unregisterNetworkCallback(it) } }
        callback = null
        retry?.cancel()
        retry = scope.launch {
            delay(3_000)
            requestWifi(hotspot)
        }
    }

    /** The sharing phone is the gateway of its own hotspot. */
    private suspend fun gateway(network: Network): String {
        repeat(20) {
            val properties = connectivity.getLinkProperties(network)
            val server = if (Build.VERSION.SDK_INT >= 30) properties?.dhcpServerAddress?.hostAddress else null
            val route = properties?.routes?.mapNotNull { it.gateway }
                ?.firstOrNull { it is Inet4Address && !it.isAnyLocalAddress }?.hostAddress
            (server ?: route)?.let { return it }
            delay(200)
        }
        return WIFI_DIRECT_HOST
    }

    private suspend fun start(requested: Hotspot, network: Network) {
        val hotspot =
            if (requested.host == Hotspot.AUTO_HOST) requested.copy(host = gateway(network)) else requested
        client.update(ClientState.Connecting(ConnectStep.ReachingPhone))
        // This Wi-Fi has no internet of its own, so tell Android to use it for our sockets anyway.
        connectivity.bindProcessToNetwork(network)
        val check = InternetCheck()
        suspend fun probe() = withContext(Dispatchers.IO) { check.viaProxy(hotspot.host, hotspot.port) }
        if (probe() == InternetCheck.Result.ProxyUnreachable) {
            return finish(ClientState.Failed(ClientError.PhoneUnreachable))
        }

        client.update(ClientState.Connecting(ConnectStep.StartingVpn))
        val descriptor = Builder()
            .setSession(getString(R.string.app_name))
            .setMtu(MTU)
            .addAddress("198.18.0.1", 32)
            .addRoute("0.0.0.0", 0) // IPv6 is not added, so Android blocks it instead of leaking it
            .addDnsServer("1.1.1.1")
            .addDnsServer("8.8.8.8")
            .addDisallowedApplication(packageName) // our own connection must not loop into the VPN
            .setUnderlyingNetworks(arrayOf(network))
            .establish()
            ?: return finish(ClientState.Failed(ClientError.VpnRefused))
        vpn = descriptor

        val config = File(cacheDir, "tunnel.yml")
        config.writeText(
            """
            tunnel:
              mtu: $MTU
              ipv4: 198.18.0.1
            socks5:
              address: ${hotspot.host}
              port: ${hotspot.port}
              udp: 'udp'
            """.trimIndent(),
        )
        val native = TunnelNative()
        if (!native.start(config.absolutePath, descriptor.fd)) {
            return finish(ClientState.Failed(ClientError.EngineFailed))
        }
        tunnel = native
        client.update(ClientState.Connected(hotspot, InternetStatus.Checking))
        client.resetTraffic()
        job?.let { parent ->
            CoroutineScope(scope.coroutineContext + parent).launch {
                while (true) {
                    val (downloaded, uploaded) = native.totals()
                    client.count(downloaded, uploaded)
                    delay(1000)
                }
            }
        }
        // Keep watching while connected. Cancelled by release().
        var last: InternetCheck.Result? = null
        while (true) {
            val began = System.currentTimeMillis()
            val result = probe()
            val took = System.currentTimeMillis() - began
            if (result != last || took > 2_000) AppLog.add("client: check $result in $took ms")
            last = result
            val online = result == InternetCheck.Result.Online
            val status = if (online) InternetStatus.Online else InternetStatus.Offline
            client.update(ClientState.Connected(hotspot, status, linkUp, link))
            delay(if (online) 10_000 else 3_000)
        }
    }

    private fun release() {
        retry?.cancel()
        job?.cancel()
        tunnel?.stop()
        tunnel = null
        vpn?.close()
        vpn = null
        callback?.let { runCatching { connectivity.unregisterNetworkCallback(it) } }
        callback = null
        connectivity.bindProcessToNetwork(null)
    }

    private fun finish(state: ClientState) {
        notifier?.cancel()
        release()
        client.update(state)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onRevoke() = finish(ClientState.Failed(ClientError.VpnRevoked))

    override fun onDestroy() {
        release()
        scope.cancel()
    }

    companion object {
        const val ACTION_STOP = "app.netshareplus.DISCONNECT"
        const val EXTRA_QR = "qr"
        const val EXTRA_HOST = "host"
        private const val WIFI_DIRECT_HOST = "192.168.49.1"
        private const val MTU = 8500
        private const val NOTIFICATION_ID = 2
    }
}
