package app.netshareplus.presentation.screens.components

import app.netshareplus.ui.*
import org.jetbrains.compose.resources.DrawableResource
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.netshareplus.domain.model.Traffic
import app.netshareplus.util.toReadableSize
import app.netshareplus.util.toReadableSpeed

/** Big round button. While active its outline wobbles like a bubble, faster when data is moving. */
@Composable
fun Orb(active: Boolean, icon: DrawableResource, label: String, busy: Boolean = false, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val morph by rememberInfiniteTransition(label = "orb").animateFloat(
        0f, 1f, infiniteRepeatable(tween(if (busy) 2200 else 4500), RepeatMode.Reverse), label = "morph",
    )
    val shape = if (active) {
        RoundedCornerShape(
            topStartPercent = (42 + 12 * morph).toInt(), topEndPercent = (54 - 10 * morph).toInt(),
            bottomEndPercent = (45 + 10 * morph).toInt(), bottomStartPercent = (54 - 12 * morph).toInt(),
        )
    } else {
        CircleShape
    }
    val fill = if (active) listOf(colors.primary, colors.secondary) else listOf(colors.surfaceContainer, colors.surfaceContainer)
    Box(Modifier.size(196.dp).border(1.dp, colors.outlineVariant, CircleShape), Alignment.Center) {
        Box(
            Modifier.size(154.dp).clip(shape).background(Brush.linearGradient(fill))
                .border(1.dp, colors.outlineVariant, shape)
                .clickable(onClickLabel = label, onClick = onClick),
            Alignment.Center,
        ) {
            Icon(painterResource(icon), label, Modifier.size(56.dp), if (active) colors.onPrimary else colors.onSurface)
        }
    }
}

/** A dot with a ring that keeps spreading, to show something is live. */
@Composable
fun PulsingDot(color: Color) {
    val at by rememberInfiniteTransition(label = "dot").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1300, easing = LinearEasing)), label = "ring",
    )
    Canvas(Modifier.size(18.dp)) {
        drawCircle(color.copy(alpha = 1f - at), radius = 4.dp.toPx() + at * 5.dp.toPx())
        drawCircle(color, radius = 4.dp.toPx())
    }
}

/** The main action of a screen: filled, coloured and lifted so it is easy to find. */
@Composable
fun PrimaryButton(text: String, icon: DrawableResource, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().shadow(14.dp, CircleShape, spotColor = colors.primary).clip(CircleShape)
            .background(Brush.horizontalGradient(listOf(colors.primary, colors.secondary)))
            .clickable(onClick = onClick).padding(vertical = 18.dp),
        Arrangement.Center,
        Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), null, Modifier.size(22.dp), colors.onPrimary)
        Text(text, Modifier.padding(start = 10.dp), color = colors.onPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
    }
}

/** Live speeds, a graph of the last minute and the total for this session. */
@Composable
fun TrafficCard(traffic: Traffic) {
    val colors = MaterialTheme.colorScheme
    FrostCard {
        Row(Modifier.fillMaxWidth()) {
            Speed(stringResource(Res.string.download), traffic.downloadBytesPerSecond, traffic.highestDownload, colors.primary, Modifier.weight(1f))
            Speed(stringResource(Res.string.upload), traffic.uploadBytesPerSecond, traffic.highestUpload, colors.tertiary, Modifier.weight(1f))
        }
        val peak = (traffic.history.maxOrNull() ?: 0L).coerceAtLeast(10_000L)
        Canvas(Modifier.fillMaxWidth().height(56.dp).padding(vertical = 8.dp)) {
            val step = size.width / (Traffic.HISTORY - 1)
            val empty = Traffic.HISTORY - traffic.history.size
            val line = Path().apply {
                moveTo(0f, size.height)
                repeat(Traffic.HISTORY) { i ->
                    val value = traffic.history.getOrElse(i - empty) { 0L }
                    lineTo(i * step, size.height - size.height * value / peak)
                }
            }
            drawPath(line, colors.primary, style = Stroke(2.5.dp.toPx()))
            val area = Path().apply { addPath(line); lineTo(size.width, size.height); close() }
            drawPath(area, Brush.verticalGradient(listOf(colors.primary.copy(alpha = 0.3f), Color.Transparent)))
            drawCircle(
                colors.primary,
                radius = 4.dp.toPx(),
                center = Offset(size.width, size.height - size.height * (traffic.history.lastOrNull() ?: 0L) / peak),
            )
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Muted(stringResource(Res.string.total_transferred))
            Text((traffic.totalDownloaded + traffic.totalUploaded).toReadableSize(), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun Speed(label: String, bytesPerSecond: Long, highest: Long, color: Color, modifier: Modifier) {
    Column(modifier) {
        Muted(label)
        Text(bytesPerSecond.toReadableSpeed(), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = color)
        Muted(stringResource(Res.string.highest, highest.toReadableSpeed()))
    }
}
