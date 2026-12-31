package app.netshareplus.domain.model

/** Traffic to one domain from all devices, as measured by the sharing phone. */
data class DomainUsage(
    val domain: String,
    val bytes: Long,
    val connections: Int,
    val active: Int,
    val lastSeen: Long,
    val devices: Set<String>,
)

/** Domains that belong to one service, shown as one row. */
data class SiteUsage(val name: String, val domains: List<DomainUsage>) {
    val bytes = domains.sumOf { it.bytes }
    val connections = domains.sumOf { it.connections }
    val active = domains.sumOf { it.active }
    val lastSeen = domains.maxOfOrNull { it.lastSeen } ?: 0L
    val devices = domains.flatMap { it.devices }.distinct().sorted().toSet()
}

enum class SiteSort { Data, Connections, Recent }

fun List<DomainUsage>.toSites(sort: SiteSort): List<SiteUsage> {
    val sites = groupBy { SiteNames.of(it.domain) }
        .map { (name, domains) -> SiteUsage(name, domains.sortedByDescending { it.bytes }) }
    return when (sort) {
        SiteSort.Data -> sites.sortedByDescending { it.bytes }
        SiteSort.Connections -> sites.sortedByDescending { it.connections }
        SiteSort.Recent -> sites.sortedByDescending { it.lastSeen }
    }
}

object SiteNames {
    /** Shown for traffic without a name, such as calls and games that connect to bare addresses. */
    const val UNNAMED = "Other"

    private val known = mapOf(
        "YouTube" to "youtube.com youtu.be googlevideo.com ytimg.com youtubei.googleapis.com youtube-nocookie.com",
        "WhatsApp" to "whatsapp.com whatsapp.net",
        "Facebook" to "facebook.com facebook.net fbcdn.net fbsbx.com messenger.com",
        "Instagram" to "instagram.com cdninstagram.com",
        "TikTok" to "tiktok.com tiktokv.com tiktokcdn.com byteoversea.com ibyteimg.com muscdn.com",
        "Netflix" to "netflix.com nflxvideo.net nflximg.net nflxso.net",
        "Snapchat" to "snapchat.com sc-cdn.net snap.com",
        "X (Twitter)" to "twitter.com x.com twimg.com",
        "Telegram" to "telegram.org t.me telegram.me",
        "Spotify" to "spotify.com scdn.co spotifycdn.com",
        "Google" to "google.com googleapis.com gstatic.com googleusercontent.com ggpht.com gvt1.com google-analytics.com",
    ).flatMap { (name, domains) -> domains.split(' ').map { it to name } }
        .sortedByDescending { it.first.length } // youtubei.googleapis.com is YouTube, not Google

    private val secondLevel = setOf("com", "co", "net", "org", "gov", "edu", "ac")

    fun of(domain: String): String {
        if (domain == UNNAMED || isAddress(domain)) return UNNAMED
        val lower = domain.lowercase().trimEnd('.')
        known.firstOrNull { (suffix, _) -> lower == suffix || lower.endsWith(".$suffix") }?.let { return it.second }
        val parts = lower.split('.')
        // example.com.pk and example.co.uk keep three parts.
        val keep = if (parts.size > 2 && parts.last().length == 2 && parts[parts.size - 2] in secondLevel) 3 else 2
        return parts.takeLast(keep).joinToString(".")
    }

    fun isAddress(host: String) = ':' in host || host.all { it.isDigit() || it == '.' }
}
