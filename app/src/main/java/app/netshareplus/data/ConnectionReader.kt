package app.netshareplus.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import app.netshareplus.domain.model.LinkInfo
import app.netshareplus.domain.model.LinkType

/** Turns Android's network properties into [LinkInfo]. */
object ConnectionReader {
    /** The connection this phone currently uses for the internet. */
    fun active(context: Context): LinkInfo {
        val connectivity = context.getSystemService(ConnectivityManager::class.java)
        val caps = connectivity.getNetworkCapabilities(connectivity.activeNetwork)
            ?: return LinkInfo(LinkType.None)
        @Suppress("DEPRECATION") // the only way to read it without watching every network
        val wifi = context.applicationContext.getSystemService(WifiManager::class.java)?.connectionInfo
        return of(caps, wifi)
    }

    fun of(caps: NetworkCapabilities, wifi: WifiInfo? = caps.transportInfo as? WifiInfo): LinkInfo {
        val type = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> LinkType.Wifi
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> LinkType.Mobile
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> LinkType.Ethernet
            else -> LinkType.Other
        }
        val info = wifi.takeIf { type == LinkType.Wifi }
        return LinkInfo(
            type = type,
            vpn = caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN),
            frequencyMhz = info?.frequency?.takeIf { it > 0 },
            signalDbm = info?.rssi?.takeIf { it in -126..-1 },
            speedMbps = info?.linkSpeed?.takeIf { it > 0 },
        )
    }
}
