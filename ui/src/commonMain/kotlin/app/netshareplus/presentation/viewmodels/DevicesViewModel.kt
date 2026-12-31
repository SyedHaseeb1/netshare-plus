package app.netshareplus.presentation.viewmodels

import androidx.lifecycle.ViewModel
import app.netshareplus.domain.model.Device
import app.netshareplus.domain.repository.SharingRepository

class DevicesViewModel(private val sharing: SharingRepository) : ViewModel() {
    val share = sharing.state
    val devices = sharing.devices

    fun toggleBlocked(device: Device) = sharing.setBlocked(device.ip, !device.blocked)
}
