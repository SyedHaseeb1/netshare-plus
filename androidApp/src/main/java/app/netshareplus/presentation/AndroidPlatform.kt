package app.netshareplus.presentation

import androidx.compose.runtime.rememberCoroutineScope
import app.netshareplus.data.client.AndroidClientRepository
import app.netshareplus.data.client.NetShareWifi
import app.netshareplus.domain.model.ClientState
import app.netshareplus.domain.model.ShareState
import app.netshareplus.domain.repository.SharingRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.netshareplus.BuildConfig
import app.netshareplus.domain.model.ClientError
import app.netshareplus.domain.model.Hotspot
import app.netshareplus.domain.model.Option
import app.netshareplus.presentation.activities.PortraitScanActivity
import app.netshareplus.presentation.helpers.askToRunInBackground
import app.netshareplus.presentation.helpers.isXiaomi
import app.netshareplus.presentation.helpers.mayRunInBackground
import app.netshareplus.presentation.helpers.openAutostartSettings
import app.netshareplus.presentation.helpers.qrBitmap
import app.netshareplus.presentation.screens.components.FrostCard
import app.netshareplus.presentation.screens.components.Muted
import app.netshareplus.presentation.screens.components.WideButton
import app.netshareplus.presentation.viewmodels.HomeViewModel
import app.netshareplus.ui.Res
import app.netshareplus.ui.background_allow
import app.netshareplus.ui.background_autostart
import app.netshareplus.ui.background_why
import app.netshareplus.ui.scan_prompt
import app.netshareplus.util.AppLog
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import org.jetbrains.compose.resources.stringResource

/** Permissions, the camera and Android's own settings screens. */
class AndroidPlatform(context: Context) : Platform {
    private val app = context.applicationContext
    private val manual = app.getSharedPreferences("manual", Context.MODE_PRIVATE)

    override val versionName = BuildConfig.VERSION_NAME
    override val versionCode = BuildConfig.VERSION_CODE
    override val buildTime = BuildConfig.BUILD_TIME
    override val options = Option.entries.toList()
    override val canScan = true
    override val showsVpn = true

    override fun log(message: String) = AppLog.add(message)

    override fun qr(text: String): ImageBitmap = qrBitmap(text).asImageBitmap()

    // "full" was stored as a boolean by earlier builds.
    override fun saved(key: String): String = manual.all[key]?.toString().orEmpty()

    override fun save(key: String, value: String) = manual.edit().putString(key, value).apply()

    @Composable
    override fun OnAppStart() {
        // Asked once when the app opens. The card on the Share screen stays until it is allowed.
        val context = LocalContext.current
        LaunchedEffect(Unit) {
            val prefs = context.getSharedPreferences("prompts", Context.MODE_PRIVATE)
            if (!prefs.getBoolean("background", false) && !context.mayRunInBackground()) {
                prefs.edit().putBoolean("background", true).apply()
                context.askToRunInBackground()
            }
        }
        ConnectToNetShareWifi()
    }

    /** While the app is open on a NetShare+ Wi-Fi, it connects by itself. */
    @Composable
    private fun ConnectToNetShareWifi() {
        val context = LocalContext.current
        val wifi = koinInject<NetShareWifi>()
        val client = koinInject<AndroidClientRepository>()
        val sharing = koinInject<SharingRepository>()
        val viewModel = koinViewModel<HomeViewModel>()
        val scope = rememberCoroutineScope()
        var host by rememberSaveable { mutableStateOf<String?>(null) }

        // Android asks once before any app may start a VPN.
        val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val found = host
            if (result.resultCode == Activity.RESULT_OK && found != null) client.connectCurrent(found)
            else client.fail(ClientError.VpnDenied)
        }
        LifecycleResumeEffect(Unit) {
            val watching = scope.launch {
                while (true) {
                    val state = client.state.value
                    if (state is ClientState.Connecting || state is ClientState.Connected) {
                        wifi.markUsed()
                    } else if (sharing.state.value !is ShareState.On && sharing.state.value !is ShareState.Starting) {
                        wifi.find()?.let { found ->
                            AppLog.add("client: on a NetShare+ Wi-Fi, connecting")
                            host = found
                            viewModel.setReceiving(true)
                            val ask = VpnService.prepare(context) // null when already allowed
                            if (ask == null) client.connectCurrent(found) else consent.launch(ask)
                        }
                    }
                    delay(3_000)
                }
            }
            onPauseOrDispose { watching.cancel() }
        }
    }

    @Composable
    override fun rememberStartSharing(start: () -> Unit, denied: () -> Unit): () -> Unit {
        // Android 13 split Wi-Fi Direct out of the location permission.
        val needed = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.NEARBY_WIFI_DEVICES
        else Manifest.permission.ACCESS_FINE_LOCATION
        val request = remember {
            if (Build.VERSION.SDK_INT >= 33) arrayOf(needed, Manifest.permission.POST_NOTIFICATIONS)
            else arrayOf(needed, Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            if (it[needed] == true) start() else denied()
        }
        return { permissions.launch(request) }
    }

    @Composable
    override fun SharingSetup(sharing: Boolean) {
        val context = LocalContext.current
        var allowed by remember { mutableStateOf(context.mayRunInBackground()) }
        // Checked again on return from Android's question or the settings screen.
        LifecycleResumeEffect(Unit) {
            allowed = context.mayRunInBackground()
            onPauseOrDispose {}
        }
        if (allowed) return
        FrostCard {
            Muted(stringResource(Res.string.background_why))
            WideButton(stringResource(Res.string.background_allow), { context.askToRunInBackground() })
            if (isXiaomi) {
                TextButton(onClick = { context.openAutostartSettings() }) {
                    Text(stringResource(Res.string.background_autostart))
                }
            }
        }
    }

    @Composable
    override fun rememberJoiner(viewModel: HomeViewModel): Joiner {
        val context = LocalContext.current
        var chosen by rememberSaveable { mutableStateOf<String?>(null) }

        val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val hotspot = chosen?.let(Hotspot::fromQrText)
            if (result.resultCode == Activity.RESULT_OK && hotspot != null) viewModel.connect(hotspot)
            else viewModel.fail(ClientError.VpnDenied)
        }
        fun connectTo(hotspot: Hotspot) {
            chosen = hotspot.toQrText()
            val ask = VpnService.prepare(context) // null when already allowed
            if (ask == null) viewModel.connect(hotspot) else consent.launch(ask)
        }
        val scanner = rememberLauncherForActivityResult(ScanContract()) { result ->
            val text = result.contents ?: return@rememberLauncherForActivityResult
            viewModel.onScanned(text, ::connectTo)
        }
        val prompt = stringResource(Res.string.scan_prompt)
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

        fun wifiOff(): Boolean {
            val off = context.applicationContext.getSystemService(WifiManager::class.java)?.isWifiEnabled == false
            if (off) viewModel.fail(ClientError.WifiOff)
            return off
        }
        return Joiner(
            scan = {
                if (!wifiOff()) {
                    if (Build.VERSION.SDK_INT >= 33) notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                    else openScanner()
                }
            },
            connect = { if (!wifiOff()) connectTo(it) },
            openWifiSettings = { context.startActivity(Intent(Settings.Panel.ACTION_WIFI)) },
        )
    }
}
