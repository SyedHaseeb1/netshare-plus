package app.netshareplus.desktop.data

import app.netshareplus.data.proxy.InternetCheck
import app.netshareplus.domain.model.ClientError
import app.netshareplus.domain.model.ClientState
import app.netshareplus.domain.model.ConnectStep
import app.netshareplus.domain.model.Hotspot
import app.netshareplus.domain.model.InternetStatus
import app.netshareplus.domain.model.Traffic
import app.netshareplus.domain.repository.ClientRepository
import app.netshareplus.util.AppLog
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlin.concurrent.thread
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Linux: the computer is already on the phone's Wi-Fi, this sends its traffic through the phone. */
class DesktopClient(
    /** How the script gets admin rights. Tests run it directly inside a private network. */
    private val asAdmin: List<String> = listOf("pkexec"),
) : ClientRepository {
    private val _state = MutableStateFlow<ClientState>(ClientState.Idle)
    override val state = _state.asStateFlow()
    private val _traffic = MutableStateFlow(Traffic())
    override val traffic = _traffic.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private var tunnel: Process? = null

    @Synchronized
    override fun connect(hotspot: Hotspot) {
        disconnect()
        _state.value = ClientState.Connecting(ConnectStep.ReachingPhone)
        job = scope.launch {
            val hotspot = join(hotspot) ?: return@launch
            _state.value = ClientState.Connecting(ConnectStep.ReachingPhone)
            val check = InternetCheck()
            var result = check.viaProxy(hotspot.host, hotspot.port)
            if (result == InternetCheck.Result.ProxyUnreachable) return@launch fail(ClientError.PhoneUnreachable)

            _state.value = ClientState.Connecting(ConnectStep.StartingVpn)
            val process = start(hotspot) ?: return@launch
            if (!isActive) return@launch stop(process)
            tunnel = process
            AppLog.add("client: connected to ${hotspot.host}:${hotspot.port}")

            _traffic.value = Traffic()
            var seconds = 0
            while (isActive) {
                val down = counter("rx_bytes")
                val up = counter("tx_bytes")
                if (down == null || up == null || !process.isAlive) return@launch fail(ClientError.EngineFailed)
                _traffic.value = _traffic.value.next(down, up)
                if (seconds % 10 == 9) launch { result = check.viaProxy(hotspot.host, hotspot.port) }
                if (!isActive) return@launch
                val online = if (result == InternetCheck.Result.Online) InternetStatus.Online else InternetStatus.Offline
                _state.value = ClientState.Connected(hotspot, online, linkUp = result != InternetCheck.Result.ProxyUnreachable)
                seconds++
                delay(1_000)
            }
        }
    }

    @Synchronized
    override fun disconnect() {
        job?.cancel()
        job = null
        tunnel?.let(::stop)
        tunnel = null
        _state.value = ClientState.Idle
    }

    override fun fail(error: ClientError) {
        AppLog.add("client: failed $error")
        tunnel?.let(::stop)
        tunnel = null
        _state.value = ClientState.Failed(error)
    }

    /**
     * Joins the phone's Wi-Fi when a name was given, and fills in the phone's address when
     * it was left out. Returns null after reporting why it could not.
     */
    private suspend fun join(hotspot: Hotspot): Hotspot? {
        val card = Network.wifiDevice()
        if (hotspot.ssid.isNotBlank()) {
            if (card == null) return null.also { fail(ClientError.WifiOff) }
            _state.value = ClientState.Connecting(ConnectStep.JoiningWifi)
            Network.run("nmcli", "device", "wifi", "rescan", "ifname", card)
            // A hotspot that just started may take a few scans to show up.
            var joined = false
            for (attempt in 1..4) {
                joined = Network.run("nmcli", "-w", "20", "device", "wifi", "connect", hotspot.ssid, "password", hotspot.password).code == 0
                if (joined) break
                delay(3_000)
                Network.run("nmcli", "device", "wifi", "rescan", "ifname", card)
            }
            if (!joined) return null.also { fail(ClientError.JoinFailed) }
        }
        if (hotspot.host != Hotspot.AUTO_HOST) return hotspot
        val routes = if (hotspot.ssid.isNotBlank()) {
            Network.run("ip", "-4", "route", "show", "default", "dev", card!!).text
        } else {
            Network.run("ip", "-4", "route", "show", "default").text
        }
        // With several networks, the phone is the router that answers on the proxy port.
        val host = Network.gateways(routes).firstOrNull { Network.listens(it, hotspot.port) }
        return if (host == null) null.also { fail(ClientError.PhoneUnreachable) } else hotspot.copy(host = host)
    }

    /** Asks for the admin password and waits until the tunnel is up. */
    private fun start(hotspot: Hotspot): Process? {
        val process = runCatching {
            val host = requireNotNull(Network.ipv4(hotspot.host))
            val script = resource("/tunnel.sh").reader().readText()
            ProcessBuilder(asAdmin + listOf("/bin/sh", "-c", script, "netshare", program().path, host, hotspot.port.toString()))
                .redirectErrorStream(true)
                .start()
        }.getOrElse {
            AppLog.add("client: cannot start, ${it.message}")
            fail(ClientError.EngineFailed)
            return null
        }
        val output = process.inputStream.bufferedReader()
        val line = generateSequence(output::readLine).firstOrNull { it == "ready" || it.startsWith("error:") }
        if (line == "ready") {
            thread(isDaemon = true) { runCatching { output.forEachLine { AppLog.add("tunnel: $it") } } }
            return process
        }
        process.outputStream.close()
        process.waitFor()
        AppLog.add("client: ${line ?: "tunnel ended with ${process.exitValue()}"}")
        // pkexec ends with 126 or 127 when the password box is closed or refused.
        fail(if (line == null && process.exitValue() in 126..127) ClientError.VpnDenied else ClientError.VpnRefused)
        return null
    }

    private fun stop(process: Process) {
        runCatching { process.outputStream.bufferedWriter().use { it.write("stop\n") } }
        process.waitFor(10, java.util.concurrent.TimeUnit.SECONDS)
    }

    private fun counter(name: String) =
        runCatching { File("/sys/class/net/netshare0/statistics/$name").readText().trim().toLong() }.getOrNull()

    private fun resource(name: String) = requireNotNull(javaClass.getResourceAsStream(name)) { "missing $name" }

    /** The tunnel program, copied out of the app so it can be run. */
    private fun program(): File {
        val target = File(System.getProperty("user.home"), ".cache/netshare-plus/hev-socks5-tunnel")
        target.parentFile.mkdirs()
        resource("/hev-socks5-tunnel").use { Files.copy(it, target.toPath(), StandardCopyOption.REPLACE_EXISTING) }
        target.setExecutable(true)
        return target
    }
}
