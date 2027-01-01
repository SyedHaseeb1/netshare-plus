package app.netshareplus.desktop

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import app.netshareplus.desktop.data.Settings
import app.netshareplus.domain.model.*
import app.netshareplus.domain.repository.*
import app.netshareplus.presentation.LocalPlatform
import app.netshareplus.presentation.Platform
import app.netshareplus.presentation.screens.AppRoot
import app.netshareplus.presentation.theme.NetShareTheme
import app.netshareplus.presentation.viewmodels.*
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.jetbrains.skia.EncodedImageFormat
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

// The README's pictures: the real screens as a phone shows them, filled with made-up data.
// ./gradlew :desktopApp:screenshots   (another place: -Pinto=/some/folder)

private val hotspot = Hotspot("DIRECT-ns-demo", "sample2345", "192.168.49.1", 8282)
private val link = LinkInfo(LinkType.Wifi, frequencyMhz = 5180, signalDbm = -48, speedMbps = 433)

private fun traffic(): Traffic {
    var traffic = Traffic()
    var down = 0L
    var up = 0L
    for (second in 0 until Traffic.HISTORY) {
        down += 900_000L + (second * 37 % 11) * 240_000L
        up += 90_000L + (second * 13 % 7) * 30_000L
        traffic = traffic.next(down, up)
    }
    return traffic
}

private class Sharing : SharingRepository {
    override val state = MutableStateFlow<ShareState>(ShareState.Off)
    override val devices = MutableStateFlow(emptyList<Device>())
    override val traffic = MutableStateFlow(Traffic())
    override val sites = MutableStateFlow(emptyList<DomainUsage>())
    override fun clearSites() = Unit
    override fun start() = Unit
    override fun stop() = Unit
    override fun setBlocked(ip: String, blocked: Boolean) = Unit

    fun on() {
        state.value = ShareState.On(hotspot, InternetStatus.Online, upstream = link, hotspotMhz = 5180)
        devices.value = listOf(
            Device("192.168.49.23", 412_000_000, online = true, blocked = false),
            Device("192.168.49.57", 96_500_000, online = true, blocked = false),
            Device("192.168.49.104", 8_200_000, online = false, blocked = false),
        )
        traffic.value = traffic()
        val now = System.currentTimeMillis()
        sites.value = listOf(
            "googlevideo.com" to 231_000_000L, "whatsapp.net" to 48_000_000L, "instagram.com" to 39_000_000L,
            "wikipedia.org" to 12_400_000L, "google.com" to 6_100_000L, "github.com" to 2_300_000L,
        ).mapIndexed { i, (domain, bytes) -> DomainUsage(domain, bytes, 40 - i * 5, if (i < 2) 3 else 0, now - i, setOf("192.168.49.23")) }
    }
}

private class Client : ClientRepository {
    override val state = MutableStateFlow<ClientState>(ClientState.Idle)
    override val traffic = MutableStateFlow(Traffic())
    override fun connect(hotspot: Hotspot) = Unit
    override fun disconnect() = Unit
    override fun fail(error: ClientError) = Unit
}

private class Preferences : SettingsRepository {
    override val themeMode = MutableStateFlow(ThemeMode.Light)
    override val palette = MutableStateFlow(Palette.Violet)
    override val options = MutableStateFlow(setOf(Option.Prefer5Ghz))
    override val customHotspot = MutableStateFlow(CustomHotspot())
    override fun setCustomHotspot(value: CustomHotspot) = Unit
    override fun setThemeMode(mode: ThemeMode) = Unit
    override fun setPalette(palette: Palette) = Unit
    override fun setOption(option: Option, enabled: Boolean) = Unit
}

private const val WIDTH = 1080
private const val HEIGHT = 2286
private const val DENSITY = 2.75f

fun main(args: Array<String>) {
    val sharing = Sharing()
    val client = Client()
    startKoin {
        modules(module {
            single<SharingRepository> { sharing }
            single<ClientRepository> { client }
            single<SettingsRepository> { Preferences() }
            single<VpnRepository> { object : VpnRepository { override val isVpnActive = flowOf(false) } }
            viewModelOf(::MainViewModel)
            viewModelOf(::HomeViewModel)
            viewModelOf(::DevicesViewModel)
            viewModelOf(::SitesViewModel)
            viewModelOf(::SettingsViewModel)
        })
    }
    val phone = object : Platform by DesktopPlatform(Settings()) {
        override val versionName = "0.2"
        override val buildTime = "sample build"
        override val options = Option.entries.toList()
        override val canScan = true
        override fun log(message: String) = Unit
        override fun saved(key: String) = ""
    }
    val folder = File(args[0]).apply { mkdirs() }

    /** Draws one screen into [name].png, after tapping each of [taps] in turn. */
    fun shot(name: String, taps: List<Offset> = emptyList(), receiving: Boolean = false, dark: Boolean = false) {
        val store = ViewModelStore()
        val owner = object : ViewModelStoreOwner { override val viewModelStore = store }
        val scene = ImageComposeScene(WIDTH, HEIGHT, Density(DENSITY)) {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner, LocalPlatform provides phone) {
                NetShareTheme(Palette.Violet, dark) {
                    val home = koinViewModel<HomeViewModel>() // the one the screens use too
                    home.setReceiving(receiving)
                    AppRoot(home)
                }
            }
        }
        var time = 0L
        fun settle() = repeat(20) { time += 100_000_000L; scene.render(time); Thread.sleep(60) } // texts load late
        settle()
        for (tap in taps) {
            scene.sendPointerEvent(PointerEventType.Press, tap)
            scene.sendPointerEvent(PointerEventType.Release, tap)
            settle()
        }
        File(folder, "$name.png").writeBytes(scene.render(time + 1).encodeToData(EncodedImageFormat.PNG)!!.bytes)
        scene.close()
    }
    fun tab(index: Int) = Offset(WIDTH * (index + 0.5f) / 4, HEIGHT - 40 * DENSITY)

    shot("ready")
    shot("get-internet", receiving = true)
    shot("settings", listOf(tab(3)))
    sharing.on()
    shot("sharing")
    val connect = Offset(540f, 1225f) // "Connect a device"
    shot("qr", listOf(connect))
    shot("no-app", listOf(connect, Offset(858f, 1896f)))
    shot("devices", listOf(tab(1)))
    shot("sites", listOf(tab(2)))
    client.state.value = ClientState.Connected(hotspot, InternetStatus.Online, link = link)
    client.traffic.value = traffic()
    shot("connected-dark", receiving = true, dark = true)
    kotlin.system.exitProcess(0)
}
