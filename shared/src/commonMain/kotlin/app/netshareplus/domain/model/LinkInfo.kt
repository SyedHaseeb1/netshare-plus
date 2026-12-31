package app.netshareplus.domain.model

enum class LinkType { Wifi, Mobile, Ethernet, Other, None }

/** What a network connection really is, as Android reports it. Unknown values are null. */
data class LinkInfo(
    val type: LinkType,
    val vpn: Boolean = false,
    val frequencyMhz: Int? = null,
    val signalDbm: Int? = null,
    val speedMbps: Int? = null,
)

enum class Signal { Strong, Good, Weak }

fun signalOf(dbm: Int) = when {
    dbm >= -55 -> Signal.Strong
    dbm >= -70 -> Signal.Good
    else -> Signal.Weak
}

/** 2437 -> "2.4 GHz", channel 6. */
fun bandOf(mhz: Int) = when {
    mhz < 3000 -> "2.4 GHz"
    mhz < 5925 -> "5 GHz"
    else -> "6 GHz"
}

fun channelOf(mhz: Int) = when {
    mhz == 2484 -> 14
    mhz < 3000 -> (mhz - 2407) / 5
    mhz < 5925 -> (mhz - 5000) / 5
    else -> (mhz - 5950) / 5
}
