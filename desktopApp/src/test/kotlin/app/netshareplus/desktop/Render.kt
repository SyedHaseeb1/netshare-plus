package app.netshareplus.desktop

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import app.netshareplus.desktop.data.DesktopClient
import app.netshareplus.desktop.data.DesktopSharing
import app.netshareplus.desktop.data.Settings
import app.netshareplus.domain.model.Palette
import app.netshareplus.presentation.LocalPlatform
import app.netshareplus.presentation.screens.AppRoot
import app.netshareplus.presentation.theme.NetShareTheme
import app.netshareplus.presentation.viewmodels.HomeViewModel
import java.io.File
import org.jetbrains.skia.EncodedImageFormat
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.context.startKoin

/** Draws the two start screens into PNG files, without opening a window: Render.kt <folder> */
fun main(args: Array<String>) {
    val settings = Settings()
    val client = DesktopClient()
    val sharing = DesktopSharing(settings, wantsHotspot = { false })
    startKoin { modules(desktopModule(settings, client, sharing)) }
    for (receiving in listOf(false, true)) {
        val store = ViewModelStore()
        val owner = object : ViewModelStoreOwner { override val viewModelStore = store }
        val scene = ImageComposeScene(860, 1720, Density(2f)) {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner, LocalPlatform provides DesktopPlatform(settings)) {
                NetShareTheme(Palette.Violet, false) {
                    val home = koinViewModel<HomeViewModel>() // the one the screens use too
                    home.setReceiving(receiving)
                    AppRoot(home)
                }
            }
        }
        repeat(20) { scene.render(it * 100_000_000L); Thread.sleep(100) } // texts and icons load late
        val image = scene.render(3_000_000_000L)
        File(args[0], if (receiving) "get.png" else "share.png").writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
        if (receiving) {
            // Tap "type the details" and draw the form too.
            scene.sendPointerEvent(PointerEventType.Press, Offset(430f, 880f))
            scene.sendPointerEvent(PointerEventType.Release, Offset(430f, 880f))
            repeat(10) { scene.render(3_100_000_000L + it * 100_000_000L); Thread.sleep(100) }
            File(args[0], "form.png").writeBytes(scene.render(5_000_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes)
        }
        scene.close()
    }
    kotlin.system.exitProcess(0)
}
