package app.netshareplus.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import app.netshareplus.desktop.data.Settings
import app.netshareplus.domain.model.Option
import app.netshareplus.presentation.Joiner
import app.netshareplus.presentation.Platform
import app.netshareplus.presentation.viewmodels.HomeViewModel
import app.netshareplus.util.AppLog
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.awt.image.BufferedImage
import kotlin.concurrent.thread

/** A computer: no camera and no permissions, so details are typed. */
class DesktopPlatform(private val settings: Settings) : Platform {
    override val versionName = "0.2.0"
    override val versionCode = 2
    override val buildTime = System.getProperty("os.name").orEmpty()
    override val options = emptyList<Option>()
    override val canScan = false
    override val showsVpn = true

    override fun log(message: String) = AppLog.add(message)

    override fun qr(text: String): ImageBitmap {
        val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 320, 320)
        val image = BufferedImage(matrix.width, matrix.height, BufferedImage.TYPE_INT_RGB)
        for (x in 0 until matrix.width) for (y in 0 until matrix.height) {
            image.setRGB(x, y, if (matrix[x, y]) 0x000000 else 0xFFFFFF)
        }
        return image.toComposeImageBitmap()
    }

    override fun saved(key: String) = settings.text("join.$key")

    override fun save(key: String, value: String) = settings.setText("join.$key", value)

    @Composable
    override fun OnAppStart() = Unit

    // Starting a hotspot or connecting runs system commands, so it stays off the window's thread.
    @Composable
    override fun rememberStartSharing(start: () -> Unit, denied: () -> Unit): () -> Unit = { thread { start() } }

    @Composable
    override fun SharingSetup(sharing: Boolean) = Unit

    @Composable
    override fun rememberJoiner(viewModel: HomeViewModel) = remember(viewModel) {
        Joiner(scan = {}, connect = { thread { viewModel.connect(it) } }, openWifiSettings = null)
    }
}
