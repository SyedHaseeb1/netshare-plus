package app.netshareplus.data.client

import app.netshareplus.domain.model.Traffic
import app.netshareplus.domain.model.ClientError
import android.content.Context
import android.content.Intent
import app.netshareplus.domain.model.ClientState
import app.netshareplus.domain.model.ConnectStep
import app.netshareplus.domain.model.Hotspot
import app.netshareplus.domain.repository.ClientRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class AndroidClientRepository(private val context: Context) : ClientRepository {
    private val _state = MutableStateFlow<ClientState>(ClientState.Idle)
    override val state = _state.asStateFlow()
    private val _traffic = MutableStateFlow(Traffic())
    override val traffic = _traffic.asStateFlow()

    override fun connect(hotspot: Hotspot) {
        _state.value = ClientState.Connecting(ConnectStep.JoiningWifi)
        context.startForegroundService(service().putExtra(TunnelVpnService.EXTRA_QR, hotspot.toQrText()))
    }

    /** Uses the Wi-Fi the phone is already on, where [host] is sharing. */
    fun connectCurrent(host: String) {
        _state.value = ClientState.Connecting(ConnectStep.ReachingPhone)
        context.startForegroundService(service().putExtra(TunnelVpnService.EXTRA_HOST, host))
    }

    override fun disconnect() {
        if (_state.value is ClientState.Connecting || _state.value is ClientState.Connected) {
            context.startService(service().setAction(TunnelVpnService.ACTION_STOP))
        }
        _state.value = ClientState.Idle
    }

    override fun fail(error: ClientError) {
        _state.value = ClientState.Failed(error)
    }

    /** Called by the VPN service as it makes progress. */
    fun update(state: ClientState) {
        _state.value = state
    }

    /** Session totals from the VPN engine, once a second. */
    fun count(downloaded: Long, uploaded: Long) {
        _traffic.value = _traffic.value.next(downloaded, uploaded)
    }

    fun resetTraffic() {
        _traffic.value = Traffic()
    }

    private fun service() = Intent(context, TunnelVpnService::class.java)
}
