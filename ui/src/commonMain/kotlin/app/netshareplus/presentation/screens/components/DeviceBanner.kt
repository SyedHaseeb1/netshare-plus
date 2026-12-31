package app.netshareplus.presentation.screens.components

import app.netshareplus.ui.*
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

data class DeviceAlert(val ip: String, val joined: Boolean)

/** Slides down from the top when a device connects or goes away. */
@Composable
fun DeviceBanner(alert: DeviceAlert?, modifier: Modifier = Modifier) {
    AnimatedContent(
        alert, modifier.statusBarsPadding(),
        transitionSpec = { (slideInVertically { -it * 2 } + fadeIn()) togetherWith (slideOutVertically { -it * 2 } + fadeOut()) },
        label = "banner",
    ) { current ->
        if (current == null) return@AnimatedContent
        val colors = MaterialTheme.colorScheme
        Surface(Modifier.padding(12.dp), CircleShape, colors.inverseSurface, colors.inverseOnSurface, shadowElevation = 12.dp) {
            Row(Modifier.padding(horizontal = 18.dp, vertical = 12.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                PulsingDot(if (current.joined) colors.tertiary else colors.inverseOnSurface)
                Text(
                    stringResource(if (current.joined) Res.string.device_joined else Res.string.device_left, current.ip),
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
