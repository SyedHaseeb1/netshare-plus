package app.netshareplus.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import app.netshareplus.domain.model.Hotspot
import app.netshareplus.domain.model.Option
import app.netshareplus.presentation.viewmodels.HomeViewModel

/** The few things the screens need that differ between a phone and a computer. */
interface Platform {
    val versionName: String
    val versionCode: Int
    val buildTime: String

    /** The settings that mean something here. */
    val options: List<Option>

    /** False without a camera: the details are typed, and the Wi-Fi name may be left empty. */
    val canScan: Boolean

    /** Whether the header says if a VPN is on. */
    val showsVpn: Boolean

    fun log(message: String)
    fun qr(text: String): ImageBitmap
    fun saved(key: String): String
    fun save(key: String, value: String)

    @Composable
    fun OnAppStart()

    /** Returns what the start button does: ask for what is needed, then [start]. */
    @Composable
    fun rememberStartSharing(start: () -> Unit, denied: () -> Unit): () -> Unit

    /** Anything to set up before or while sharing. */
    @Composable
    fun SharingSetup(sharing: Boolean)

    @Composable
    fun rememberJoiner(viewModel: HomeViewModel): Joiner
}

class Joiner(
    val scan: () -> Unit,
    val connect: (Hotspot) -> Unit,
    /** Null where apps cannot open the Wi-Fi switch. */
    val openWifiSettings: (() -> Unit)?,
)

val LocalPlatform = staticCompositionLocalOf<Platform> { error("No platform given") }
