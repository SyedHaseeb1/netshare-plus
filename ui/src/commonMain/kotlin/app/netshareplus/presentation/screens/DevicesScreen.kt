package app.netshareplus.presentation.screens

import app.netshareplus.ui.*
import app.netshareplus.presentation.theme.StatusOnline
import app.netshareplus.presentation.screens.components.PulsingDot
import androidx.compose.material3.MaterialTheme
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.netshareplus.domain.model.ShareState
import app.netshareplus.presentation.screens.components.FrostCard
import app.netshareplus.presentation.screens.components.Muted
import app.netshareplus.presentation.viewmodels.DevicesViewModel
import app.netshareplus.util.toReadableSize
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun DevicesScreen(viewModel: DevicesViewModel = koinViewModel()) {
    val share by viewModel.share.collectAsState()
    val devices by viewModel.devices.collectAsState()
    Text(stringResource(Res.string.nav_devices), fontSize = 30.sp, fontWeight = FontWeight.Bold)
    if (devices.isEmpty()) {
        FrostCard {
            Text(stringResource(Res.string.devices_empty), fontWeight = FontWeight.Bold)
            Muted(
                if (share is ShareState.On) stringResource(Res.string.devices_waiting)
                else stringResource(Res.string.devices_start),
            )
        }
        return
    }
    val total = devices.sumOf { it.usedBytes }
    FrostCard {
        Muted(stringResource(Res.string.session_total))
        Text(total.toReadableSize(), fontSize = 26.sp, fontWeight = FontWeight.Bold)
    }
    devices.forEach { device ->
        FrostCard {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (device.online) PulsingDot(StatusOnline)
                        Text(device.ip, fontWeight = FontWeight.Bold)
                    }
                    val status = if (device.blocked) stringResource(Res.string.device_blocked) else if (device.online) stringResource(Res.string.device_active) else stringResource(Res.string.device_idle)
                    Muted(stringResource(Res.string.device_usage, device.usedBytes.toReadableSize(), status))
                    LinearProgressIndicator(
                        { device.usedBytes.toFloat() / total.coerceAtLeast(1) },
                        Modifier.fillMaxWidth().padding(top = 8.dp),
                    )
                }
                FilledTonalButton(onClick = { viewModel.toggleBlocked(device) }) { Text(if (device.blocked) stringResource(Res.string.unblock) else stringResource(Res.string.block)) }
            }
        }
    }
}
