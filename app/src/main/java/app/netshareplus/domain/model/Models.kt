package app.netshareplus.domain.model

enum class ThemeMode { Light, Dark, System }

enum class Palette { Violet, Emerald, Gold }

enum class Option(val default: Boolean) { Prefer5Ghz(true), KeepScreenAwake(false) }

/** [online] means it used the connection in the last half minute. */
data class Device(val ip: String, val usedBytes: Long, val online: Boolean, val blocked: Boolean)

/** Speeds, session highs and totals, and the combined speed of the last [HISTORY] seconds. */
data class Traffic(
    val downloadBytesPerSecond: Long = 0,
    val uploadBytesPerSecond: Long = 0,
    val totalDownloaded: Long = 0,
    val totalUploaded: Long = 0,
    val history: List<Long> = emptyList(),
    val highestDownload: Long = 0,
    val highestUpload: Long = 0,
) {
    /** The next reading, given the new session totals one second later. */
    fun next(downloaded: Long, uploaded: Long): Traffic {
        val down = (downloaded - totalDownloaded).coerceAtLeast(0)
        val up = (uploaded - totalUploaded).coerceAtLeast(0)
        return Traffic(
            down, up, downloaded, uploaded,
            history = (history + (down + up)).takeLast(HISTORY),
            highestDownload = maxOf(highestDownload, down),
            highestUpload = maxOf(highestUpload, up),
        )
    }

    companion object {
        const val HISTORY = 60
    }
}

enum class ShareError { NoWifiDirect, WifiUnavailable, WifiBusy, CreateFailed, PortInUse }

enum class ClientError { WifiOff, NotOurCode, VpnDenied, JoinFailed, WifiLost, PhoneUnreachable, VpnRefused, EngineFailed, VpnRevoked }

enum class InternetStatus { Checking, Online, Offline }

sealed interface ShareState {
    data object Off : ShareState
    data object Starting : ShareState
    data class On(
        val hotspot: Hotspot,
        val internet: InternetStatus = InternetStatus.Checking,
        /** False while Android has taken the Wi-Fi network away, for example when Wi-Fi is off. */
        val networkUp: Boolean = true,
        /** True when Android chose the name and password, so they differ on every start. */
        val temporaryName: Boolean = false,
        /** Where the internet comes from. */
        val upstream: LinkInfo? = null,
        /** The hotspot's channel. Android does not tell for the local-only hotspot. */
        val hotspotMhz: Int? = null,
    ) : ShareState
    data class Failed(val error: ShareError) : ShareState
}

enum class ConnectStep { JoiningWifi, ReachingPhone, StartingVpn }

sealed interface ClientState {
    data object Idle : ClientState
    data class Connecting(val step: ConnectStep) : ClientState
    data class Connected(
        val hotspot: Hotspot,
        val internet: InternetStatus,
        /** False while the Wi-Fi link is being rejoined. VPN mode stays on. */
        val linkUp: Boolean = true,
        /** The Wi-Fi link to the sharing phone. */
        val link: LinkInfo? = null,
    ) : ClientState
    data class Failed(val error: ClientError) : ClientState
}
