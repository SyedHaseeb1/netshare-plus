package app.netshareplus.presentation.helpers

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Soft colour glow behind the screen; stronger while connected. */
@Composable
fun Modifier.aura(active: Boolean): Modifier {
    val violet = MaterialTheme.colorScheme.primary
    val teal = MaterialTheme.colorScheme.tertiary
    val strength by animateFloatAsState(if (active) 0.4f else 0.22f, tween(800), label = "aura")
    return drawBehind {
        fun glow(color: Color, center: Offset, radius: Float) = drawCircle(
            Brush.radialGradient(listOf(color.copy(alpha = strength), Color.Transparent), center, radius),
            radius, center,
        )
        glow(violet, Offset(size.width * 0.1f, size.height * 0.05f), size.width * 0.9f)
        glow(teal, Offset(size.width, size.height * 0.35f), size.width * 0.75f)
    }
}
