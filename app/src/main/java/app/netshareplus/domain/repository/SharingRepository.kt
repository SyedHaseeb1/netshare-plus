package app.netshareplus.domain.repository

import app.netshareplus.domain.model.Device
import app.netshareplus.domain.model.ShareState
import app.netshareplus.domain.model.Traffic
import kotlinx.coroutines.flow.StateFlow

interface SharingRepository {
    val state: StateFlow<ShareState>
    val devices: StateFlow<List<Device>>
    val traffic: StateFlow<Traffic>
    fun start()
    fun stop()
    fun setBlocked(ip: String, blocked: Boolean)
}
