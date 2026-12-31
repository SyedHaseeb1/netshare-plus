package app.netshareplus.util

import kotlin.math.roundToLong

/** 1_200_000_000 -> "1.2 GB" */
fun Long.toReadableSize(): String {
    val (value, unit) = when {
        this >= 1_000_000_000 -> this / 1e9 to "GB"
        this >= 1_000_000 -> this / 1e6 to "MB"
        this >= 1_000 -> this / 1e3 to "KB"
        else -> toDouble() to "B"
    }
    if (value >= 100 || unit == "B") return "${value.roundToLong()} $unit"
    val tenths = (value * 10).roundToLong()
    return "${tenths / 10}.${tenths % 10} $unit"
}

fun Long.toReadableSpeed() = "${toReadableSize()}/s"
