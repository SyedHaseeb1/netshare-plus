package app.netshareplus.presentation.screens

import android.content.Context
import androidx.compose.ui.platform.LocalContext
import app.netshareplus.presentation.helpers.askToRunInBackground
import app.netshareplus.presentation.helpers.mayRunInBackground
import app.netshareplus.util.AppLog
import androidx.compose.runtime.mutableStateOf
import app.netshareplus.presentation.screens.components.DeviceBanner
import app.netshareplus.presentation.screens.components.DeviceAlert
import app.netshareplus.domain.model.Device
import kotlinx.coroutines.delay
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.Alignment
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.netshareplus.R
import app.netshareplus.domain.model.ClientState
import app.netshareplus.domain.model.ShareState
import app.netshareplus.presentation.helpers.aura
import app.netshareplus.presentation.viewmodels.HomeViewModel
import org.koin.androidx.compose.koinViewModel

@Composable
fun AppRoot(home: HomeViewModel = koinViewModel()) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val share by home.share.collectAsState()
    val receiving by home.receiving.collectAsState()
    val connection by home.connection.collectAsState()
    val vpnOn by home.vpnActive.collectAsState()
    val connected = if (receiving) connection is ClientState.Connected else share is ShareState.On
    val tabs = listOf(R.string.nav_home to R.drawable.ic_home, R.string.nav_devices to R.drawable.ic_devices, R.string.nav_sites to R.drawable.ic_sites, R.string.nav_settings to R.drawable.ic_settings)

    val devices by home.devices.collectAsState()
    var alert by remember { mutableStateOf<DeviceAlert?>(null) }
    var known by remember { mutableStateOf(devices.onlineIps()) }
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(devices.onlineIps()) {
        val now = devices.onlineIps()
        val joined = (now - known).firstOrNull()
        val left = (known - now).firstOrNull()
        known = now
        if (joined != null || left != null) {
            alert = DeviceAlert(joined ?: left.orEmpty(), joined != null)
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
    LaunchedEffect(alert) {
        if (alert != null) {
            delay(3500)
            alert = null
        }
    }

    LaunchedEffect(tab) { AppLog.add("ui: tab ${listOf("Home", "Devices", "Sites", "Settings")[tab]}") }

    // Asked once when the app opens. The card on the Share screen stays until it is allowed.
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences("prompts", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("background", false) && !context.mayRunInBackground()) {
            prefs.edit().putBoolean("background", true).apply()
            context.askToRunInBackground()
        }
    }

    Box(Modifier.fillMaxSize()) {
    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                tabs.forEachIndexed { i, (label, icon) ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Icon(painterResource(icon), null) },
                        label = { Text(stringResource(label)) },
                    )
                }
            }
        },
    ) { inner ->
        Column(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).aura(connected)
                .padding(inner)
                // The Sites tab scrolls its own list, so its header stays in place.
                .then(if (tab == SITES_TAB) Modifier else Modifier.verticalScroll(rememberScrollState()))
                .padding(horizontal = 18.dp, vertical = 12.dp),
            Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Text(stringResource(R.string.app_name), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                val status = when {
                    tab == 0 && receiving -> if (connection is ClientState.Connected) stringResource(R.string.vpn_mode) else ""
                    vpnOn -> stringResource(R.string.vpn_on)
                    else -> stringResource(R.string.vpn_off)
                }
                val warning = !vpnOn && !(tab == 0 && receiving)
                Text(status, color = if (warning) Color(0xFF9A6700) else MaterialTheme.colorScheme.tertiary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            when (tab) {
                0 -> HomeScreen()
                1 -> DevicesScreen()
                SITES_TAB -> SitesScreen()
                else -> SettingsScreen()
            }
        }
    }
    DeviceBanner(alert, Modifier.align(Alignment.TopCenter))
    }
}

private const val SITES_TAB = 2

private fun List<Device>.onlineIps() = filter { it.online }.map { it.ip }.toSet()
