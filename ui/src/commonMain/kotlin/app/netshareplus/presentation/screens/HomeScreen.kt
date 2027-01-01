package app.netshareplus.presentation.screens

import org.jetbrains.compose.resources.StringResource
import app.netshareplus.presentation.LocalPlatform
import app.netshareplus.ui.*
import app.netshareplus.domain.model.CustomHotspot
import app.netshareplus.presentation.screens.components.SoftField
import androidx.compose.runtime.LaunchedEffect
import app.netshareplus.presentation.screens.components.channelText
import app.netshareplus.presentation.screens.components.linkText
import app.netshareplus.presentation.screens.components.LinkRow
import app.netshareplus.presentation.theme.StatusOffline
import app.netshareplus.presentation.theme.StatusOnline
import app.netshareplus.presentation.screens.components.TrafficCard
import app.netshareplus.presentation.screens.components.PulsingDot
import app.netshareplus.presentation.screens.components.PrimaryButton
import app.netshareplus.presentation.screens.components.Orb
import androidx.compose.material3.rememberModalBottomSheetState
import app.netshareplus.domain.model.InternetStatus
import app.netshareplus.presentation.helpers.message
import app.netshareplus.domain.model.ClientError
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.netshareplus.domain.model.ClientState
import app.netshareplus.domain.model.ConnectStep
import app.netshareplus.domain.model.Hotspot
import app.netshareplus.domain.model.ShareState
import app.netshareplus.presentation.screens.components.FrostCard
import app.netshareplus.presentation.screens.components.Muted
import app.netshareplus.presentation.screens.components.Segmented
import app.netshareplus.presentation.screens.components.WideButton
import app.netshareplus.presentation.viewmodels.HomeViewModel
import org.koin.compose.viewmodel.koinViewModel

private val Warning = Color(0xFF9A6700)
private const val BUSY = 50_000L // bytes per second

@Composable
fun HomeScreen(viewModel: HomeViewModel = koinViewModel()) {
    val receiving by viewModel.receiving.collectAsState()
    Segmented(listOf(stringResource(Res.string.tab_share), stringResource(Res.string.tab_get)), if (receiving) 1 else 0) { viewModel.setReceiving(it == 1) }
    if (receiving) JoinPane(viewModel) else SharePane(viewModel)
}

@Composable
private fun Centered(content: @Composable () -> Unit) =
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) { content() }

@Composable
private fun Title(title: String, subtitle: String) = Centered {
    Text(title, fontSize = 24.sp, fontWeight = FontWeight.Bold)
    Muted(subtitle)
}

@Composable
private fun SharePane(viewModel: HomeViewModel) {
    val share by viewModel.share.collectAsState()
    val devices by viewModel.devices.collectAsState()
    val traffic by viewModel.traffic.collectAsState()
    var showQr by rememberSaveable { mutableStateOf(false) }
    var denied by rememberSaveable { mutableStateOf(false) }

    val platform = LocalPlatform.current
    val start = platform.rememberStartSharing(
        start = { denied = false; viewModel.toggleSharing() },
        denied = { denied = true },
    )

    val on = share as? ShareState.On
    Centered {
        Orb(on != null, Res.drawable.ic_power, stringResource(Res.string.cd_toggle_sharing), busy = traffic.downloadBytesPerSecond > BUSY) {
            if (share is ShareState.On || share is ShareState.Starting) viewModel.toggleSharing()
            else start()
        }
    }
    val active = devices.count { it.online }
    when (share) {
        is ShareState.On -> Title(stringResource(Res.string.status_sharing), pluralStringResource(Res.plurals.devices_active, active, active))
        ShareState.Starting -> Title(stringResource(Res.string.status_starting), stringResource(Res.string.status_creating))
        else -> Title(stringResource(Res.string.status_ready), stringResource(Res.string.status_tap))
    }
    val problem = (share as? ShareState.Failed)?.let { stringResource(it.error.message()) }
        ?: if (denied) stringResource(Res.string.error_permission) else null
    if (problem != null) Centered { Text(problem, color = Warning, textAlign = TextAlign.Center) }
    platform.SharingSetup(on != null)
    if (on == null) return

    if (!on.networkUp) Centered { Text(stringResource(Res.string.hotspot_paused), color = Warning, textAlign = TextAlign.Center) }
    InternetLine(on.internet, Res.string.no_internet_here)
    PrimaryButton(stringResource(Res.string.connect_device), Res.drawable.ic_scan) { showQr = true }
    on.upstream?.let { upstream ->
        val shown = "from ${linkText(upstream)}; hotspot ${on.hotspotMhz?.let { channelText(it) } ?: "local only"}"
        // Signal and speed change all the time, so log only when the network or channel does.
        LaunchedEffect(upstream.type, upstream.vpn, upstream.frequencyMhz, on.hotspotMhz) { platform.log("ui: connection card: $shown") }
        FrostCard {
            LinkRow(stringResource(Res.string.link_from), linkText(upstream))
            val hotspot = on.hotspotMhz?.let { channelText(it) } ?: stringResource(Res.string.link_local)
            LinkRow(stringResource(Res.string.link_hotspot), hotspot)
            val from = upstream.frequencyMhz
            if (from != null && on.hotspotMhz != null && from != on.hotspotMhz) {
                Text(stringResource(Res.string.link_mismatch), color = Warning, fontSize = 12.sp)
            }
        }
    }
    TrafficCard(traffic)
    if (showQr) QrSheet(on.hotspot, on.temporaryName) { showQr = false }
}

@Composable
private fun InternetLine(status: InternetStatus, offlineText: StringResource) {
    val color = when (status) {
        InternetStatus.Checking -> MaterialTheme.colorScheme.onSurfaceVariant
        InternetStatus.Online -> StatusOnline
        InternetStatus.Offline -> StatusOffline
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
        PulsingDot(color)
        Text(
        stringResource(
            when (status) {
                InternetStatus.Checking -> Res.string.internet_checking
                InternetStatus.Online -> Res.string.internet_online
                InternetStatus.Offline -> offlineText
            },
        ),
        color = color,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
    )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QrSheet(hotspot: Hotspot, temporaryName: Boolean, onClose: () -> Unit) {
    var kind by rememberSaveable { mutableIntStateOf(0) }
    val platform = LocalPlatform.current
    // Sharing on the current network has no Wi-Fi of its own, so only the proxy details apply.
    val ownWifi = hotspot.ssid.isNotEmpty()
    // The third choice is for a device without the app: it opens the page the proxy serves.
    val setup = ownWifi && kind == 2
    val page = "http://${hotspot.host}:${hotspot.port}"
    val image = remember(hotspot, setup) { platform.qr(if (setup) page else hotspot.toQrText()) }
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onClose, sheetState = sheet, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).padding(bottom = 24.dp),
            Arrangement.spacedBy(12.dp),
        ) {
            Centered { Text(stringResource(if (ownWifi) Res.string.scan_to_connect else Res.string.connect_device), fontSize = 24.sp, fontWeight = FontWeight.Bold) }
            if (ownWifi) Centered {
                Image(
                    image, stringResource(Res.string.cd_qr),
                    Modifier.size(220.dp).clip(RoundedCornerShape(24.dp)).background(Color.White).padding(8.dp),
                    filterQuality = FilterQuality.None,
                )
            }
            if (!ownWifi) Centered { Muted(stringResource(Res.string.no_code)) }
            if (temporaryName) Centered { Muted(stringResource(Res.string.temporary_name)) }
            if (ownWifi) Segmented(listOf(stringResource(Res.string.kind_app), stringResource(Res.string.kind_other), stringResource(Res.string.kind_setup)), kind) { kind = it }
            if (kind == 0 && ownWifi) {
                Centered { Muted(stringResource(Res.string.qr_hint)) }
            } else if (setup) {
                Centered { Muted(stringResource(Res.string.setup_hint)) }
                SelectionContainer { Centered { Text(page, fontWeight = FontWeight.Bold) } }
            } else {
                SelectionContainer {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (ownWifi) {
                            Muted(stringResource(Res.string.manual_join))
                            Text(stringResource(Res.string.manual_wifi, hotspot.ssid, hotspot.password), fontWeight = FontWeight.Bold)
                        }
                        Muted(stringResource(Res.string.manual_proxy))
                        Text(stringResource(Res.string.manual_address, hotspot.host, hotspot.port), fontWeight = FontWeight.Bold)
                        Muted(stringResource(Res.string.setup_address, page))
                    }
                }
            }
            WideButton(stringResource(Res.string.done), onClose)
        }
    }
}

@Composable
private fun JoinPane(viewModel: HomeViewModel) {
    val platform = LocalPlatform.current
    val connection by viewModel.connection.collectAsState()
    val received by viewModel.received.collectAsState()
    val joiner = platform.rememberJoiner(viewModel)
    var typing by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(connection::class, (connection as? ClientState.Failed)?.error) {
        platform.log("ui: get internet shows ${connection::class.simpleName} ${(connection as? ClientState.Failed)?.error ?: ""}")
    }

    when (val state = connection) {
        ClientState.Idle, is ClientState.Failed -> {
            Centered {
                Orb(false, Res.drawable.ic_scan, stringResource(Res.string.cd_scan)) {
                    if (platform.canScan) joiner.scan() else typing = !typing
                }
            }
            if (platform.canScan) Title(stringResource(Res.string.scan_to_connect), stringResource(Res.string.no_settings))
            else Title(stringResource(Res.string.desktop_scan_title), stringResource(Res.string.desktop_scan_hint))
            Centered { Muted(stringResource(Res.string.sites_notice)) }
            ManualJoin(typing, { typing = true }, joiner.connect)
            if (state is ClientState.Failed) Centered { Text(stringResource(state.error.message()), color = Warning, textAlign = TextAlign.Center) }
            val openWifi = joiner.openWifiSettings
            if (openWifi != null && state is ClientState.Failed && state.error == ClientError.WifiOff) {
                // Apps may not switch Wi-Fi on. This panel is one tap away from it.
                WideButton(stringResource(Res.string.turn_on_wifi), openWifi)
            }
        }
        is ClientState.Connecting -> {
            Text(stringResource(Res.string.connecting), fontSize = 30.sp, fontWeight = FontWeight.Bold)
            FrostCard {
                Muted(
                    when (state.step) {
                        ConnectStep.JoiningWifi -> stringResource(Res.string.step_joining)
                        ConnectStep.ReachingPhone -> stringResource(Res.string.step_reaching)
                        ConnectStep.StartingVpn -> stringResource(Res.string.step_vpn)
                    },
                )
            }
            Centered { TextButton(onClick = viewModel::disconnect) { Text(stringResource(Res.string.cancel)) } }
        }
        is ClientState.Connected -> {
            Centered { Orb(true, Res.drawable.ic_power, stringResource(Res.string.disconnect), received.downloadBytesPerSecond > BUSY, viewModel::disconnect) }
            Title(stringResource(Res.string.connected), stringResource(Res.string.connected_detail))
            InternetLine(state.internet, if (state.linkUp) Res.string.no_internet else Res.string.reconnecting)
            state.link?.let { link ->
                FrostCard { LinkRow(stringResource(Res.string.link_to_sharer), linkText(link)) }
            }
            TrafficCard(received)
            Centered { Muted(stringResource(Res.string.sites_notice)) }
            WideButton(stringResource(Res.string.disconnect), viewModel::disconnect)
        }
    }
}

/** For a device that cannot scan: type the name and password shown under "Other device". */
@Composable
private fun ManualJoin(open: Boolean, onOpen: () -> Unit, onConnect: (Hotspot) -> Unit) {
    val platform = LocalPlatform.current
    var name by rememberSaveable { mutableStateOf(platform.saved("name")) }
    var password by rememberSaveable { mutableStateOf(platform.saved("password")) }
    // With Wi-Fi off the sharing phone's name is Android's choice and has no fixed start.
    var fullName by rememberSaveable { mutableStateOf(platform.saved("full") == "true") }
    if (!open) {
        Centered { TextButton(onClick = onOpen) { Text(stringResource(Res.string.manual_open)) } }
        return
    }
    val prefix = if (fullName) null else CustomHotspot.PREFIX
    val ssid = if (prefix == null || name.isBlank()) name else prefix + name.trim().removePrefix(prefix)
    val joined = !platform.canScan && name.isBlank()
    val hotspot = if (joined) Hotspot("", "", Hotspot.AUTO_HOST, Hotspot.DEFAULT_PORT) else Hotspot.typed(ssid, password)
    FrostCard {
        Muted(stringResource(if (platform.canScan) Res.string.manual_help else Res.string.desktop_manual_help))
        SoftField(
            name, { name = it }, stringResource(if (fullName) Res.string.manual_name_full else Res.string.manual_name),
            Modifier.padding(top = 8.dp), prefix = prefix,
        )
        TextButton(onClick = { fullName = !fullName }) {
            Text(stringResource(if (fullName) Res.string.manual_use_prefix else Res.string.manual_no_prefix), fontSize = 12.sp)
        }
        SoftField(password, { password = it }, stringResource(Res.string.hotspot_password), Modifier.padding(vertical = 8.dp))
        WideButton(stringResource(Res.string.manual_connect), {
            if (hotspot != null) {
                platform.save("name", name)
                platform.save("password", password)
                platform.save("full", fullName.toString())
                onConnect(hotspot)
            }
        })
    }
}
