package app.netshareplus.presentation.screens

import app.netshareplus.domain.model.CustomHotspot
import app.netshareplus.presentation.screens.components.SoftField
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.netshareplus.presentation.helpers.isXiaomi
import app.netshareplus.presentation.helpers.openAutostartSettings
import app.netshareplus.presentation.helpers.askToRunInBackground
import app.netshareplus.presentation.helpers.mayRunInBackground
import android.content.Context
import androidx.compose.runtime.LaunchedEffect
import app.netshareplus.util.AppLog
import app.netshareplus.presentation.screens.components.channelText
import app.netshareplus.presentation.screens.components.linkText
import app.netshareplus.presentation.screens.components.LinkRow
import android.provider.Settings
import android.net.wifi.WifiManager
import android.content.Intent
import app.netshareplus.presentation.theme.StatusOffline
import app.netshareplus.presentation.theme.StatusOnline
import app.netshareplus.presentation.screens.components.TrafficCard
import app.netshareplus.presentation.screens.components.PulsingDot
import app.netshareplus.presentation.screens.components.PrimaryButton
import app.netshareplus.presentation.screens.components.Orb
import androidx.compose.material3.rememberModalBottomSheetState
import app.netshareplus.domain.model.InternetStatus
import app.netshareplus.presentation.activities.PortraitScanActivity
import app.netshareplus.presentation.helpers.message
import app.netshareplus.domain.model.ClientError
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import android.Manifest
import android.app.Activity
import android.net.VpnService
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.netshareplus.R
import app.netshareplus.domain.model.ClientState
import app.netshareplus.domain.model.ConnectStep
import app.netshareplus.domain.model.Hotspot
import app.netshareplus.domain.model.ShareState
import app.netshareplus.presentation.helpers.qrBitmap
import app.netshareplus.presentation.screens.components.FrostCard
import app.netshareplus.presentation.screens.components.Muted
import app.netshareplus.presentation.screens.components.Segmented
import app.netshareplus.presentation.screens.components.WideButton
import app.netshareplus.presentation.viewmodels.HomeViewModel
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import org.koin.androidx.compose.koinViewModel

private val Warning = Color(0xFF9A6700)
private const val BUSY = 50_000L // bytes per second

@Composable
fun HomeScreen(viewModel: HomeViewModel = koinViewModel()) {
    val receiving by viewModel.receiving.collectAsState()
    Segmented(listOf(stringResource(R.string.tab_share), stringResource(R.string.tab_get)), if (receiving) 1 else 0) { viewModel.setReceiving(it == 1) }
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

    // Android 13 split Wi-Fi Direct out of the location permission.
    val needed = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.NEARBY_WIFI_DEVICES
    else Manifest.permission.ACCESS_FINE_LOCATION
    val request = remember {
        if (Build.VERSION.SDK_INT >= 33) arrayOf(needed, Manifest.permission.POST_NOTIFICATIONS)
        else arrayOf(needed, Manifest.permission.ACCESS_COARSE_LOCATION)
    }
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(context.mayRunInBackground()) }
    // Checked again on return from Android's question or the settings screen.
    LifecycleResumeEffect(Unit) {
        allowed = context.mayRunInBackground()
        onPauseOrDispose {}
    }
    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        denied = it[needed] != true
        if (!denied) {
            viewModel.toggleSharing()
        }
    }

    val on = share as? ShareState.On
    Centered {
        Orb(on != null, R.drawable.ic_power, stringResource(R.string.cd_toggle_sharing), busy = traffic.downloadBytesPerSecond > BUSY) {
            if (share is ShareState.On || share is ShareState.Starting) viewModel.toggleSharing()
            else permissions.launch(request)
        }
    }
    val active = devices.count { it.online }
    when (share) {
        is ShareState.On -> Title(stringResource(R.string.status_sharing), pluralStringResource(R.plurals.devices_active, active, active))
        ShareState.Starting -> Title(stringResource(R.string.status_starting), stringResource(R.string.status_creating))
        else -> Title(stringResource(R.string.status_ready), stringResource(R.string.status_tap))
    }
    val problem = (share as? ShareState.Failed)?.let { stringResource(it.error.message()) }
        ?: if (denied) stringResource(R.string.error_permission) else null
    if (problem != null) Centered { Text(problem, color = Warning, textAlign = TextAlign.Center) }
    if (!allowed) {
        FrostCard {
            Muted(stringResource(R.string.background_why))
            WideButton(stringResource(R.string.background_allow), { context.askToRunInBackground() })
            if (isXiaomi) {
                TextButton(onClick = { context.openAutostartSettings() }) { Text(stringResource(R.string.background_autostart)) }
            }
        }
    }
    if (on == null) return

    if (!on.networkUp) Centered { Text(stringResource(R.string.hotspot_paused), color = Warning, textAlign = TextAlign.Center) }
    InternetLine(on.internet, R.string.no_internet_here)
    PrimaryButton(stringResource(R.string.connect_device), R.drawable.ic_scan) { showQr = true }
    on.upstream?.let { upstream ->
        val shown = "from ${linkText(upstream)}; hotspot ${on.hotspotMhz?.let { channelText(it) } ?: "local only"}"
        // Signal and speed change all the time, so log only when the network or channel does.
        LaunchedEffect(upstream.type, upstream.vpn, upstream.frequencyMhz, on.hotspotMhz) { AppLog.add("ui: connection card: $shown") }
        FrostCard {
            LinkRow(stringResource(R.string.link_from), linkText(upstream))
            val hotspot = on.hotspotMhz?.let { channelText(it) } ?: stringResource(R.string.link_local)
            LinkRow(stringResource(R.string.link_hotspot), hotspot)
            val from = upstream.frequencyMhz
            if (from != null && on.hotspotMhz != null && from != on.hotspotMhz) {
                Text(stringResource(R.string.link_mismatch), color = Warning, fontSize = 12.sp)
            }
        }
    }
    TrafficCard(traffic)
    if (showQr) QrSheet(on.hotspot, on.temporaryName) { showQr = false }
}

@Composable
private fun InternetLine(status: InternetStatus, offlineText: Int) {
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
                InternetStatus.Checking -> R.string.internet_checking
                InternetStatus.Online -> R.string.internet_online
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
    val image = remember(hotspot) { qrBitmap(hotspot.toQrText()).asImageBitmap() }
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onClose, sheetState = sheet, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).padding(bottom = 24.dp),
            Arrangement.spacedBy(12.dp),
        ) {
            Centered { Text(stringResource(R.string.scan_to_connect), fontSize = 24.sp, fontWeight = FontWeight.Bold) }
            Centered {
                Image(
                    image, stringResource(R.string.cd_qr),
                    Modifier.size(220.dp).clip(RoundedCornerShape(24.dp)).background(Color.White).padding(8.dp),
                    filterQuality = FilterQuality.None,
                )
            }
            if (temporaryName) Centered { Muted(stringResource(R.string.temporary_name)) }
            Segmented(listOf(stringResource(R.string.kind_app), stringResource(R.string.kind_other)), kind) { kind = it }
            if (kind == 0) {
                Centered { Muted(stringResource(R.string.qr_hint)) }
            } else {
                SelectionContainer {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Muted(stringResource(R.string.manual_join))
                        Text(stringResource(R.string.manual_wifi, hotspot.ssid, hotspot.password), fontWeight = FontWeight.Bold)
                        Muted(stringResource(R.string.manual_proxy))
                        Text(stringResource(R.string.manual_address, hotspot.host, hotspot.port), fontWeight = FontWeight.Bold)
                    }
                }
            }
            WideButton(stringResource(R.string.done), onClose)
        }
    }
}

@Composable
private fun JoinPane(viewModel: HomeViewModel) {
    val context = LocalContext.current
    val connection by viewModel.connection.collectAsState()
    val received by viewModel.received.collectAsState()
    var scanned by rememberSaveable { mutableStateOf<String?>(null) }

    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val hotspot = scanned?.let(Hotspot::fromQrText)
        if (result.resultCode == Activity.RESULT_OK && hotspot != null) viewModel.connect(hotspot)
        else viewModel.fail(ClientError.VpnDenied)
    }
    val scanner = rememberLauncherForActivityResult(ScanContract()) { result ->
        val text = result.contents ?: return@rememberLauncherForActivityResult
        viewModel.onScanned(text) { hotspot ->
            scanned = text
            val ask = VpnService.prepare(context) // null when already allowed
            if (ask == null) viewModel.connect(hotspot) else consent.launch(ask)
        }
    }
    fun connectTo(hotspot: Hotspot) {
        scanned = hotspot.toQrText()
        val ask = VpnService.prepare(context) // null when already allowed
        if (ask == null) viewModel.connect(hotspot) else consent.launch(ask)
    }
    val prompt = stringResource(R.string.scan_prompt)
    fun openScanner() = scanner.launch(
        ScanOptions()
            .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
            .setPrompt(prompt)
            .setBeepEnabled(false)
            .setOrientationLocked(false)
            .setCaptureActivity(PortraitScanActivity::class.java),
    )

    // Connecting works either way; the permission only lets the notification show.
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { openScanner() }
    fun scan() {
        if (context.applicationContext.getSystemService(WifiManager::class.java)?.isWifiEnabled == false) {
            return viewModel.fail(ClientError.WifiOff)
        }
        if (Build.VERSION.SDK_INT >= 33) notifications.launch(Manifest.permission.POST_NOTIFICATIONS) else openScanner()
    }

    LaunchedEffect(connection::class, (connection as? ClientState.Failed)?.error) {
        AppLog.add("ui: get internet shows ${connection::class.simpleName} ${(connection as? ClientState.Failed)?.error ?: ""}")
    }

    fun connectByHand(hotspot: Hotspot) {
        if (context.applicationContext.getSystemService(WifiManager::class.java)?.isWifiEnabled == false) {
            viewModel.fail(ClientError.WifiOff)
        } else {
            connectTo(hotspot)
        }
    }

    when (val state = connection) {
        ClientState.Idle, is ClientState.Failed -> {
            Centered { Orb(false, R.drawable.ic_scan, stringResource(R.string.cd_scan), onClick = ::scan) }
            Title(stringResource(R.string.scan_to_connect), stringResource(R.string.no_settings))
            Centered { Muted(stringResource(R.string.sites_notice)) }
            ManualJoin(::connectByHand)
            if (state is ClientState.Failed) Centered { Text(stringResource(state.error.message()), color = Warning, textAlign = TextAlign.Center) }
            if (state is ClientState.Failed && state.error == ClientError.WifiOff) {
                // Apps may not switch Wi-Fi on. This panel is one tap away from it.
                WideButton(stringResource(R.string.turn_on_wifi), { context.startActivity(Intent(Settings.Panel.ACTION_WIFI)) })
            }
        }
        is ClientState.Connecting -> {
            Text(stringResource(R.string.connecting), fontSize = 30.sp, fontWeight = FontWeight.Bold)
            FrostCard {
                Muted(
                    when (state.step) {
                        ConnectStep.JoiningWifi -> stringResource(R.string.step_joining)
                        ConnectStep.ReachingPhone -> stringResource(R.string.step_reaching)
                        ConnectStep.StartingVpn -> stringResource(R.string.step_vpn)
                    },
                )
            }
            Centered { TextButton(onClick = viewModel::disconnect) { Text(stringResource(R.string.cancel)) } }
        }
        is ClientState.Connected -> {
            Centered { Orb(true, R.drawable.ic_power, stringResource(R.string.disconnect), received.downloadBytesPerSecond > BUSY, viewModel::disconnect) }
            Title(stringResource(R.string.connected), stringResource(R.string.connected_detail))
            InternetLine(state.internet, if (state.linkUp) R.string.no_internet else R.string.reconnecting)
            state.link?.let { link ->
                FrostCard { LinkRow(stringResource(R.string.link_to_sharer), linkText(link)) }
            }
            TrafficCard(received)
            Centered { Muted(stringResource(R.string.sites_notice)) }
            WideButton(stringResource(R.string.disconnect), viewModel::disconnect)
        }
    }
}

/** For a phone that cannot scan: type the name and password shown under "Other device". */
@Composable
private fun ManualJoin(onConnect: (Hotspot) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("manual", Context.MODE_PRIVATE) }
    var open by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf(prefs.getString("name", "").orEmpty()) }
    var password by rememberSaveable { mutableStateOf(prefs.getString("password", "").orEmpty()) }
    if (!open) {
        Centered { TextButton(onClick = { open = true }) { Text(stringResource(R.string.manual_open)) } }
        return
    }
    // With Wi-Fi off the sharing phone's name is Android's choice and has no fixed start.
    var fullName by rememberSaveable { mutableStateOf(prefs.getBoolean("full", false)) }
    val prefix = if (fullName) null else CustomHotspot.PREFIX
    val ssid = if (prefix == null || name.isBlank()) name else prefix + name.trim().removePrefix(prefix)
    val hotspot = Hotspot.typed(ssid, password)
    FrostCard {
        Muted(stringResource(R.string.manual_help))
        SoftField(
            name, { name = it }, stringResource(if (fullName) R.string.manual_name_full else R.string.manual_name),
            Modifier.padding(top = 8.dp), prefix = prefix,
        )
        TextButton(onClick = { fullName = !fullName }) {
            Text(stringResource(if (fullName) R.string.manual_use_prefix else R.string.manual_no_prefix), fontSize = 12.sp)
        }
        SoftField(password, { password = it }, stringResource(R.string.hotspot_password), Modifier.padding(vertical = 8.dp))
        WideButton(stringResource(R.string.manual_connect), {
            if (hotspot != null) {
                prefs.edit().putString("name", name).putString("password", password).putBoolean("full", fullName).apply()
                onConnect(hotspot)
            }
        })
    }
}
