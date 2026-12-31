package app.netshareplus.domain.repository

import app.netshareplus.domain.model.Traffic
import app.netshareplus.domain.model.ClientError
import app.netshareplus.domain.model.ClientState
import app.netshareplus.domain.model.Hotspot
import kotlinx.coroutines.flow.StateFlow

interface ClientRepository {
    val state: StateFlow<ClientState>
    val traffic: StateFlow<Traffic>

    /** The user must already have allowed VPN mode. */
    fun connect(hotspot: Hotspot)
    fun disconnect()
    fun fail(error: ClientError)
}
