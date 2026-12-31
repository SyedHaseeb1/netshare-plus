package app.netshareplus.presentation.activities

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import app.netshareplus.presentation.AndroidPlatform
import app.netshareplus.presentation.LocalPlatform
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.netshareplus.domain.model.ThemeMode
import app.netshareplus.presentation.screens.AppRoot
import app.netshareplus.presentation.theme.NetShareTheme
import app.netshareplus.presentation.viewmodels.MainViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val viewModel by viewModel<MainViewModel>()
        setContent {
            val themeMode by viewModel.themeMode.collectAsState()
            val palette by viewModel.palette.collectAsState()
            val dark = when (themeMode) {
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
                ThemeMode.System -> isSystemInDarkTheme()
            }
            val keepScreenOn by viewModel.keepScreenOn.collectAsState()
            LaunchedEffect(keepScreenOn) {
                val flag = WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                if (keepScreenOn) window.addFlags(flag) else window.clearFlags(flag)
            }
            // Status bar icons must follow the app theme, not the phone theme.
            LaunchedEffect(dark) {
                val style = if (dark) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            val platform = remember { AndroidPlatform(this) }
            CompositionLocalProvider(LocalPlatform provides platform) {
                NetShareTheme(palette, dark) {
                    AppRoot()
                }
            }
        }
    }
}
