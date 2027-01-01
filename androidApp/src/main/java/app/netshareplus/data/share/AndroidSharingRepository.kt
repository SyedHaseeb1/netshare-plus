package app.netshareplus.data.share

import app.netshareplus.BuildConfig
import app.netshareplus.data.ConnectionReader
import app.netshareplus.util.AppLog
import app.netshareplus.domain.model.DomainUsage
import app.netshareplus.util.inSubnet
import android.net.wifi.WifiManager
import kotlinx.coroutines.withContext
import app.netshareplus.domain.model.InternetStatus
import app.netshareplus.data.proxy.InternetCheck
import app.netshareplus.domain.model.ShareError
import android.content.Context
import android.content.Intent
import app.netshareplus.data.proxy.Portal
import app.netshareplus.data.proxy.ProxyServer
import app.netshareplus.domain.model.Device
import app.netshareplus.domain.model.Hotspot
import app.netshareplus.domain.model.Option
import app.netshareplus.domain.model.ShareState
import app.netshareplus.domain.model.Traffic
import app.netshareplus.domain.repository.SettingsRepository
import app.netshareplus.domain.repository.SharingRepository
import java.io.File
import java.io.IOException
import java.net.InetAddress
import java.security.SecureRandom
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AndroidSharingRepository(
    private val context: Context,
    private val settings: SettingsRepository,
) : SharingRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val group = WifiDirectGroup(context)
    private val localHotspot = LocalHotspot(context)
    private var proxy: ProxyServer? = null

    /** The network devices are on. Only they may use the proxy. */
    @Volatile
    private var network: Network? = null
    private var job: Job? = null

    private val _state = MutableStateFlow<ShareState>(ShareState.Off)
    override val state = _state.asStateFlow()
    private val _devices = MutableStateFlow(emptyList<Device>())
    override val devices = _devices.asStateFlow()
    private val _traffic = MutableStateFlow(Traffic())
    override val traffic = _traffic.asStateFlow()
    private val _sites = MutableStateFlow(emptyList<DomainUsage>())
    override val sites = _sites.asStateFlow()

    override fun clearSites() {
        proxy?.sites?.clear()
        _sites.value = emptyList()
    }

    override fun start() {
        if (_state.value is ShareState.Starting || _state.value is ShareState.On) return
        _state.value = ShareState.Starting
        AppLog.add("sharing: starting")
        context.startForegroundService(Intent(context, ShareService::class.java))
        job = scope.launch {
            val created = createNetwork()
            val current = created.network ?: return@launch fail(created.error ?: ShareError.CreateFailed)
            network = current
            val hotspot = current.hotspot
            val server = ProxyServer(
                port = PORT,
                allowClient = ::isOnHotspot,
                allowTarget = { !it.isLoopbackAddress && !it.isAnyLocalAddress && !it.isLinkLocalAddress },
                log = { if (!it.startsWith("connection from")) AppLog.add("proxy: $it") },
                portal = Portal(installableApk(), "netshare-plus-${BuildConfig.VERSION_NAME}.apk"),
            )
            try {
                server.start()
            } catch (_: IOException) {
                return@launch fail(ShareError.PortInUse)
            }
            proxy = server
            _state.value = ShareState.On(hotspot, temporaryName = current.direct == false)
            AppLog.add("sharing: on, ${if (current.direct) "Wi-Fi Direct" else "local hotspot"}")
            launch { watchInternet() }
            launch { keepNetworkUp() }
            publishStats(server)
        }
    }

    override fun stop() {
        AppLog.add("sharing: stopped")
        shutDown()
        _state.value = ShareState.Off
    }

    override fun setBlocked(ip: String, blocked: Boolean) {
        val server = proxy ?: return
        if (blocked) server.block(ip) else server.blocked -= ip
        _devices.value = _devices.value.map { if (it.ip == ip) it.copy(blocked = blocked) else it }
    }

    private fun fail(error: ShareError) {
        AppLog.add("sharing: failed $error")
        shutDown()
        _state.value = ShareState.Failed(error)
    }

    private fun shutDown() {
        job?.cancel()
        proxy?.close()
        proxy = null
        group.remove()
        localHotspot.stop()
        network = null
        _devices.value = emptyList()
        _traffic.value = Traffic()
        _sites.value = emptyList()
    }

    /**
     * Wi-Fi Direct keeps the same name, but needs the Wi-Fi switch on. With it off, use
     * Android's local hotspot, so sharing mobile data does not depend on Wi-Fi.
     */
    private suspend fun createNetwork(): Created {
        val wifiOn = context.applicationContext.getSystemService(WifiManager::class.java)?.isWifiEnabled == true
        if (wifiOn) {
            val hotspot = directHotspot()
            val error = group.create(hotspot.ssid, hotspot.password, isOn(Option.Prefer5Ghz))
            if (error != null) return Created(error = error)
            return Created(Network(hotspot, InetAddress.getByName(DIRECT_HOST), 24, direct = true))
        }
        group.remove()
        return when (val result = localHotspot.start()) {
            is LocalHotspot.Result.Failed -> Created(error = result.error)
            is LocalHotspot.Result.Started -> {
                val address = result.address.address
                val hotspot = Hotspot(result.ssid, result.password, address.hostAddress.orEmpty(), PORT)
                Created(Network(hotspot, address, result.address.networkPrefixLength.toInt(), direct = false))
            }
        }
    }

    /** Android can take the network away, for example when Wi-Fi is switched. Make a new one. */
    private suspend fun keepNetworkUp() {
        while (true) {
            delay(3_000)
            val current = network ?: return
            var up = if (current.direct) group.exists() else localHotspot.isUp
            if (!up) {
                AppLog.add("hotspot: gone, creating again")
                createNetwork().network?.let {
                    network = it
                    up = true
                }
            }
            val latest = network ?: return
            val upstream = ConnectionReader.active(context)
            val hotspotMhz = if (latest.direct) group.frequency() else null
            (_state.value as? ShareState.On)?.let {
                _state.value = it.copy(hotspot = latest.hotspot, networkUp = up, temporaryName = !latest.direct, upstream = upstream, hotspotMhz = hotspotMhz)
            }
        }
    }

    private suspend fun watchInternet() {
        val check = InternetCheck()
        while (true) {
            val online = withContext(Dispatchers.IO) { check.direct() } == InternetCheck.Result.Online
            val status = if (online) InternetStatus.Online else InternetStatus.Offline
            val previous = (_state.value as? ShareState.On)?.internet
            if (previous != null && previous != status) AppLog.add("sharing: internet $status")
            (_state.value as? ShareState.On)?.let { _state.value = it.copy(internet = status) }
            delay(if (online) 10_000 else 3_000)
        }
    }

    private suspend fun publishStats(server: ProxyServer) {
        while (true) {
            delay(1000)
            val now = System.currentTimeMillis()
            val stats = server.clients.toSortedMap()
            val before = _devices.value.filter { it.online }.map { it.ip }.toSet()
            _devices.value = stats.map { (ip, it) ->
                val online = ip !in server.blocked && (it.connections.get() > 0 || now - it.lastSeen < ONLINE_WINDOW)
                Device(ip, it.downloaded.get() + it.uploaded.get(), online, ip in server.blocked)
            }
            val after = _devices.value.filter { it.online }.map { it.ip }.toSet()
            (after - before).forEach { AppLog.add("device: $it connected") }
            (before - after).forEach { AppLog.add("device: $it idle or gone") }
            _sites.value = server.sites.snapshot()
            _traffic.value = _traffic.value.next(
                stats.values.sumOf { it.downloaded.get() },
                stats.values.sumOf { it.uploaded.get() },
            )
        }
    }

    /** This app's own file, for other phones to install. A split install has no single file that works. */
    private fun installableApk() = context.applicationInfo
        .takeIf { it.splitSourceDirs.isNullOrEmpty() }
        ?.let { File(it.sourceDir) }

    private fun isOn(option: Option) = option in settings.options.value

    /** Only devices on this phone's own hotspot, so it is never an open proxy elsewhere. */
    private fun isOnHotspot(address: InetAddress): Boolean {
        if (address.isLoopbackAddress) return true
        val current = network ?: return false
        return address.inSubnet(current.gateway, current.prefixLength)
    }

    /** The chosen name and password, or ones made once and reused, so devices can rejoin. */
    private fun directHotspot(): Hotspot {
        val prefs = context.getSharedPreferences("hotspot", Context.MODE_PRIVATE)
        fun saved(key: String, make: () -> String) =
            prefs.getString(key, null) ?: make().also { prefs.edit().putString(key, it).apply() }
        val ssid = saved("ssid") { "DIRECT-ns-" + random(4) }
        val password = saved("password") { random(10) }
        val custom = settings.customHotspot.value
        return Hotspot(custom.ssidOr(ssid), custom.passwordOr(password), DIRECT_HOST, PORT)
    }

    private fun random(length: Int): String {
        val random = SecureRandom()
        return String(CharArray(length) { ALPHABET[random.nextInt(ALPHABET.length)] })
    }

    private class Network(val hotspot: Hotspot, val gateway: InetAddress, val prefixLength: Int, val direct: Boolean)

    private class Created(val network: Network? = null, val error: ShareError? = null)

    private companion object {
        const val DIRECT_HOST = "192.168.49.1" // Android always uses this for a Wi-Fi Direct owner
        const val PORT = 8282
        const val ONLINE_WINDOW = 30_000
        const val ALPHABET = "abcdefghjkmnpqrstuvwxyz23456789"
    }
}
