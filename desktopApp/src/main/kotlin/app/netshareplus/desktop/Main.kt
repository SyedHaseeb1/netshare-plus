package app.netshareplus.desktop

import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.BitmapPainter
import org.jetbrains.compose.resources.decodeToImageBitmap
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import app.netshareplus.desktop.data.DesktopClient
import app.netshareplus.desktop.data.DesktopSharing
import app.netshareplus.desktop.data.Settings
import app.netshareplus.domain.model.ThemeMode
import app.netshareplus.domain.repository.ClientRepository
import app.netshareplus.domain.repository.SettingsRepository
import app.netshareplus.domain.repository.SharingRepository
import app.netshareplus.domain.repository.VpnRepository
import app.netshareplus.presentation.LocalPlatform
import app.netshareplus.presentation.screens.AppRoot
import app.netshareplus.presentation.theme.NetShareTheme
import app.netshareplus.presentation.viewmodels.DevicesViewModel
import app.netshareplus.presentation.viewmodels.HomeViewModel
import app.netshareplus.presentation.viewmodels.MainViewModel
import app.netshareplus.presentation.viewmodels.SettingsViewModel
import app.netshareplus.presentation.viewmodels.SitesViewModel
import app.netshareplus.util.AppLog
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

fun main() {
    val logs = File(System.getProperty("user.home"), ".local/state/netshare-plus").apply { mkdirs() }
    AppLog.init(logs)
    val settings = Settings()
    val client = DesktopClient()
    val sharing = DesktopSharing(settings)
    // Closing the window, logging out and Ctrl+C must all leave the network as it was.
    Runtime.getRuntime().addShutdownHook(
        Thread {
            client.disconnect()
            sharing.stop()
        },
    )
    startKoin { modules(desktopModule(settings, client, sharing)) }
    val platform = DesktopPlatform(settings)

    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "NetShare+",
            icon = remember { appIcon() },
            state = rememberWindowState(size = DpSize(430.dp, 860.dp)), // the phone layout
        ) {
            val main = koinViewModel<MainViewModel>()
            val mode by main.themeMode.collectAsState()
            val palette by main.palette.collectAsState()
            val dark = mode == ThemeMode.Dark || mode == ThemeMode.System && isSystemInDarkTheme()
            CompositionLocalProvider(LocalPlatform provides platform) {
                NetShareTheme(palette, dark) { AppRoot() }
            }
        }
    }
}

fun desktopModule(settings: Settings, client: DesktopClient, sharing: DesktopSharing) = module {
    single<SettingsRepository> { settings }
    single<SharingRepository> { sharing }
    single<ClientRepository> { client }
    single<VpnRepository> { DesktopVpn() }
    viewModelOf(::MainViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::DevicesViewModel)
    viewModelOf(::SitesViewModel)
    viewModelOf(::SettingsViewModel)
}

/** A VPN on a computer shows up as a tunnel device. Our own does not count. */
class DesktopVpn : VpnRepository {
    override val isVpnActive = flow {
        while (true) {
            val devices = java.net.NetworkInterface.getNetworkInterfaces().toList()
            emit(devices.any { it.isUp && (it.name.startsWith("tun") || it.name.startsWith("wg")) })
            delay(3_000)
        }
    }.flowOn(Dispatchers.IO)
}

/** The same drawing as the Android app's icon. */
private fun appIcon() = BitmapPainter(
    requireNotNull(object {}.javaClass.getResourceAsStream("/icon.png")).use { it.readBytes() }.decodeToImageBitmap(),
)

