package app.netshareplus.data.client

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import app.netshareplus.data.proxy.isNetShareHost
import app.netshareplus.domain.model.Hotspot
import java.net.Inet4Address
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Finds a NetShare+ host on the Wi-Fi this phone is already on. Each join is offered once. */
class NetShareWifi(context: Context) {
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)
    private val done = mutableSetOf<Long>()

    /** The host's address, or null when there is none, or this join was already used. */
    suspend fun find(): String? {
        for (network in wifiNetworks()) {
            if (network.networkHandle in done) continue
            val router = router(network) ?: continue
            val found = withContext(Dispatchers.IO) { isNetShareHost(router, Hotspot.DEFAULT_PORT, network.socketFactory) }
            if (found) {
                done += network.networkHandle
                return router
            }
        }
        return null
    }

    /** Called while connected, so that disconnecting is not undone at once. */
    fun markUsed() {
        wifiNetworks().forEach { done += it.networkHandle }
    }

    @Suppress("DEPRECATION") // the replacement is a callback; this is read while the app is open
    private fun wifiNetworks(): List<Network> = connectivity.allNetworks.filter {
        val capabilities = connectivity.getNetworkCapabilities(it) ?: return@filter false
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
            !capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
    }

    private fun router(network: Network): String? {
        val properties = connectivity.getLinkProperties(network) ?: return null
        val server = if (Build.VERSION.SDK_INT >= 30) properties.dhcpServerAddress?.hostAddress else null
        return server ?: properties.routes.mapNotNull { it.gateway }
            .firstOrNull { it is Inet4Address && !it.isAnyLocalAddress }?.hostAddress
    }
}
