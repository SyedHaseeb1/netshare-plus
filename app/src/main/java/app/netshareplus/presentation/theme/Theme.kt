package app.netshareplus.presentation.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import app.netshareplus.domain.model.Palette

/** The accent colours of one palette, from design/v4.html. */
private class Accents(val primary: Long, val secondary: Long, val tertiary: Long, val onPrimary: Long, val container: Long)

private fun Palette.accents(dark: Boolean) = when (this) {
    Palette.Violet ->
        if (dark) Accents(0xFF8B7CFF, 0xFFD174FF, 0xFF4EE6D0, 0xFF100A33, 0xFF2B2650)
        else Accents(0xFF7460F5, 0xFFC05CF2, 0xFF0B8577, 0xFFFFFFFF, 0xFFEDE9FE)
    Palette.Emerald ->
        if (dark) Accents(0xFF2FD49A, 0xFF8FE9A8, 0xFFF0CD85, 0xFF00291C, 0xFF123D2E)
        else Accents(0xFF0E9A6C, 0xFF35BD83, 0xFF8A6508, 0xFFFFFFFF, 0xFFDDF5EA)
    Palette.Gold ->
        if (dark) Accents(0xFFE3B65C, 0xFFFFE0A3, 0xFF8FB4FF, 0xFF2E2000, 0xFF443616)
        else Accents(0xFFA67A10, 0xFFD0A032, 0xFF2457B5, 0xFFFFFFFF, 0xFFFAEFD2)
}

private fun scheme(palette: Palette, dark: Boolean): ColorScheme {
    val a = palette.accents(dark)
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val text = if (dark) Color(0xFFF3F1FB) else Color(0xFF191626)
    val background = if (dark) Color(0xFF0B0A14) else Color.White
    val surface = if (dark) Color(0xFF171525) else Color(0xFFF8F7FD)
    return base.copy(
        primary = Color(a.primary), onPrimary = Color(a.onPrimary),
        secondary = Color(a.secondary), tertiary = Color(a.tertiary),
        primaryContainer = Color(a.container), onPrimaryContainer = text,
        secondaryContainer = Color(a.container), onSecondaryContainer = text,
        background = background, onBackground = text,
        surface = background, onSurface = text,
        surfaceVariant = surface, onSurfaceVariant = if (dark) Color(0xFFA5A1BD) else Color(0xFF625E78),
        surfaceContainer = surface, surfaceContainerHighest = surface,
        surfaceContainerLow = if (dark) surface else Color.White,
        outlineVariant = Color(a.primary).copy(alpha = 0.14f),
    )
}

@Composable
fun NetShareTheme(palette: Palette, dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme(palette, dark), content = content)
}
