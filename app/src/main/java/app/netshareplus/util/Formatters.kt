package app.netshareplus.util

import java.util.Locale

/** 1_200_000_000 -> "1.2 GB" */
fun Long.toReadableSize(): String {
    val (value, unit) = when {
        this >= 1_000_000_000 -> this / 1e9 to "GB"
        this >= 1_000_000 -> this / 1e6 to "MB"
        this >= 1_000 -> this / 1e3 to "KB"
        else -> toDouble() to "B"
    }
    val pattern = if (value >= 100 || unit == "B") "%.0f %s" else "%.1f %s"
    return String.format(Locale.US, pattern, value, unit)
}

fun Long.toReadableSpeed() = "${toReadableSize()}/s"
