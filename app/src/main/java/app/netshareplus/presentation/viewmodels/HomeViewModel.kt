package app.netshareplus.presentation.viewmodels

import app.netshareplus.domain.model.ClientError
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.netshareplus.domain.model.Hotspot
import app.netshareplus.domain.model.ShareState
import app.netshareplus.domain.repository.ClientRepository
import app.netshareplus.domain.repository.SharingRepository
import app.netshareplus.domain.repository.VpnRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn

class HomeViewModel(
    private val sharing: SharingRepository,
    private val client: ClientRepository,
    vpnRepository: VpnRepository,
) : ViewModel() {
    val share = sharing.state
    val devices = sharing.devices
    val traffic = sharing.traffic
    val connection = client.state
    val received = client.traffic

    val vpnActive = vpnRepository.isVpnActive
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _receiving = MutableStateFlow(false)
    val receiving = _receiving.asStateFlow()

    fun setReceiving(receiving: Boolean) {
        _receiving.value = receiving
    }

    fun toggleSharing() {
        if (share.value is ShareState.On || share.value is ShareState.Starting) sharing.stop()
        else {
            client.disconnect() // a phone cannot give and get through this app at once
            sharing.start()
        }
    }

    fun onScanned(text: String, onValid: (Hotspot) -> Unit) {
        val hotspot = Hotspot.fromQrText(text)
        if (hotspot == null) client.fail(ClientError.NotOurCode) else onValid(hotspot)
    }

    fun connect(hotspot: Hotspot) {
        sharing.stop()
        client.connect(hotspot)
    }

    fun disconnect() = client.disconnect()

    fun fail(error: ClientError) = client.fail(error)
}
