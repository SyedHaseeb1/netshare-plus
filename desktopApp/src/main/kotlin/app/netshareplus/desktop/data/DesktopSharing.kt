package app.netshareplus.desktop.data

import java.nio.file.StandardCopyOption
import java.nio.file.Files
import java.io.File
import app.netshareplus.data.proxy.InternetCheck
import app.netshareplus.data.proxy.Portal
import app.netshareplus.data.proxy.ProxyServer
import app.netshareplus.domain.model.CustomHotspot
import app.netshareplus.domain.model.Device
import app.netshareplus.domain.model.DomainUsage
import app.netshareplus.domain.model.Hotspot
import app.netshareplus.domain.model.InternetStatus
import app.netshareplus.domain.model.ShareError
import app.netshareplus.domain.model.ShareState
import app.netshareplus.domain.model.Traffic
import app.netshareplus.domain.repository.SharingRepository
import app.netshareplus.util.AppLog
import app.netshareplus.util.inSubnet
import java.io.IOException
import java.net.InetAddress
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Shares this computer's internet through the proxy. Like a phone, it makes a Wi-Fi Direct network
 * of its own and stays on its Wi-Fi. Without a Wi-Fi card, devices on the same network use it.
 */
class DesktopSharing(
    private val settings: Settings,
    private val wantsHotspot: () -> Boolean = { Network.wifiDevice() != null },
    /** How the hotspot script gets admin rights. */
    private val asAdmin: List<String> = listOf("pkexec"),
) : SharingRepository {
    private val _state = MutableStateFlow<ShareState>(ShareState.Off)
    override val state = _state.asStateFlow()
    private val _devices = MutableStateFlow(emptyList<Device>())
    override val devices = _devices.asStateFlow()
    private val _traffic = MutableStateFlow(Traffic())
    override val traffic = _traffic.asStateFlow()
    private val _sites = MutableStateFlow(emptyList<DomainUsage>())
    override val sites = _sites.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private var proxy: ProxyServer? = null
    private var hotspotScript: Process? = null

    @Volatile
    private var own: Pair<InetAddress, Int>? = null

    override fun start() {
        shutDown()
        _state.value = ShareState.Starting
        job = scope.launch {
            val createHotspot = wantsHotspot()
            val (device, hotspot) = if (createHotspot) makeHotspot() ?: return@launch else useNetwork() ?: return@launch
            val (address, prefix) = Network.addressOf(device) ?: return@launch fail(ShareError.WifiUnavailable)
            own = InetAddress.getByName(address) to prefix
            val server = ProxyServer(
                port = Hotspot.DEFAULT_PORT,
                allowClient = ::isNearby,
                allowTarget = { !it.isLoopbackAddress && !it.isAnyLocalAddress && !it.isLinkLocalAddress },
                log = { if (!it.startsWith("connection from")) AppLog.add("proxy: $it") },
                portal = Portal(androidApp()),
            )
            try {
                server.start()
            } catch (_: IOException) {
                return@launch fail(ShareError.PortInUse)
            }
            if (!isActive) return@launch server.close()
            proxy = server
            _state.value = ShareState.On(hotspot.copy(host = address))
            AppLog.add("sharing: on, ${if (createHotspot) "own hotspot" else "current network"}")
            watch(server)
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
        _devices.update { list -> list.map { if (it.ip == ip) it.copy(blocked = blocked) else it } }
    }

    override fun clearSites() {
        proxy?.sites?.clear()
        _sites.value = emptyList()
    }

    /** The network this computer is already on. */
    private fun useNetwork(): Pair<String, Hotspot>? {
        val (device, _) = Network.uplink() ?: return null.also { fail(ShareError.WifiUnavailable) }
        return device to Hotspot("", "", "", Hotspot.DEFAULT_PORT)
    }

    private fun makeHotspot(): Pair<String, Hotspot>? {
        val card = Network.wifiDevice() ?: return null.also { fail(ShareError.WifiUnavailable) }
        val custom = settings.customHotspot.value
        val name = custom.ssidOr(settings.saved("autoName") { CustomHotspot.PREFIX + random(4) })
        val password = custom.passwordOr(settings.saved("autoSecret") { random(10) })
        val frequency = Network.hotspotFrequency(Network.run("iw", "dev", card, "info").text)
        AppLog.add("hotspot: starting on $frequency MHz")
        val script = requireNotNull(javaClass.getResourceAsStream("/hotspot.sh")).reader().readText()
        val process = try {
            ProcessBuilder(asAdmin + listOf("/bin/sh", "-c", script, "netshare", card, name, frequency.toString()))
                .redirectErrorStream(true)
                .start()
        } catch (e: IOException) {
            AppLog.add("hotspot: cannot start, ${e.message}")
            return null.also { fail(ShareError.CreateFailed) }
        }
        process.outputStream.write("$password\n".toByteArray())
        process.outputStream.flush()
        val output = process.inputStream.bufferedReader()
        val line = generateSequence(output::readLine).firstOrNull { it.startsWith("ready ") || it.startsWith("error:") }
        if (line?.startsWith("ready ") != true) {
            process.outputStream.close()
            AppLog.add("hotspot: ${line?.replace(password, "***") ?: "ended with ${process.waitFor()}"}")
            return null.also { fail(ShareError.CreateFailed) }
        }
        hotspotScript = process
        return line.removePrefix("ready ") to Hotspot(name, password, "", Hotspot.DEFAULT_PORT)
    }

    private fun random(length: Int) = (1..length).map { "abcdefghijkmnpqrstuvwxyz23456789".random() }.joinToString("")

    private fun isNearby(address: InetAddress): Boolean {
        if (address.isLoopbackAddress) return true
        val (mine, prefix) = own ?: return false
        return address.inSubnet(mine, prefix)
    }

    private suspend fun watch(server: ProxyServer) = coroutineScope {
        // On its own, because it waits many seconds when offline and the lists must keep moving.
        var internet = InternetStatus.Checking
        launch {
            while (true) {
                internet = if (InternetCheck().direct() == InternetCheck.Result.Online) InternetStatus.Online else InternetStatus.Offline
                delay(10_000)
            }
        }
        while (isActive) {
            val now = System.currentTimeMillis()
            _devices.value = server.clients.map { (ip, stats) ->
                Device(ip, stats.downloaded.get() + stats.uploaded.get(), now - stats.lastSeen < 30_000, ip in server.blocked)
            }.sortedByDescending { it.usedBytes }
            _traffic.value = _traffic.value.next(
                server.clients.values.sumOf { it.downloaded.get() },
                server.clients.values.sumOf { it.uploaded.get() },
            )
            _sites.value = server.sites.snapshot()
            _state.update { if (it is ShareState.On) it.copy(internet = internet) else it }
            delay(1_000)
        }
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
        own = null
        // Closing its input makes the script take the hotspot down.
        hotspotScript?.let {
            runCatching { it.outputStream.close() }
            it.waitFor(10, TimeUnit.SECONDS)
        }
        hotspotScript = null
        _devices.value = emptyList()
        _traffic.value = Traffic()
        _sites.value = emptyList()
    }
}

/** The Android app this program carries, copied out so the hotspot's page can send it. */
internal fun androidApp(folder: File = File(System.getProperty("user.home"), ".cache/netshare-plus")): File? {
    val source = DesktopSharing::class.java.getResourceAsStream("/netshare-plus.apk") ?: return null
    return runCatching {
        folder.mkdirs()
        val name = DesktopSharing::class.java.getResource("/netshare-plus.apk.name")?.readText()
        val target = File(folder, name ?: "netshare-plus.apk")
        source.use { Files.copy(it, target.toPath(), StandardCopyOption.REPLACE_EXISTING) }
        target
    }.getOrNull()
}

