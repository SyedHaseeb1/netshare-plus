package app.netshareplus.presentation.screens.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import app.netshareplus.R
import app.netshareplus.domain.model.LinkInfo
import app.netshareplus.domain.model.LinkType
import app.netshareplus.domain.model.Signal
import app.netshareplus.domain.model.bandOf
import app.netshareplus.domain.model.channelOf
import app.netshareplus.domain.model.signalOf

@Composable
fun channelText(mhz: Int) = stringResource(R.string.link_band, bandOf(mhz), channelOf(mhz))

/** "Wi-Fi · 5 GHz ch 157 · Strong · 400 Mbps · VPN" */
@Composable
fun linkText(link: LinkInfo): String {
    val parts = mutableListOf(
        stringResource(
            when (link.type) {
                LinkType.Wifi -> R.string.link_wifi
                LinkType.Mobile -> R.string.link_mobile
                LinkType.Ethernet -> R.string.link_ethernet
                LinkType.Other -> R.string.link_other
                LinkType.None -> R.string.link_none
            },
        ),
    )
    link.frequencyMhz?.let { parts += channelText(it) }
    link.signalDbm?.let {
        parts += stringResource(
            when (signalOf(it)) {
                Signal.Strong -> R.string.signal_strong
                Signal.Good -> R.string.signal_good
                Signal.Weak -> R.string.signal_weak
            },
        )
    }
    link.speedMbps?.let { parts += stringResource(R.string.link_speed, it) }
    if (link.vpn) parts += stringResource(R.string.link_vpn)
    return parts.joinToString(" · ")
}

@Composable
fun LinkRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
        Muted(label)
        Text(value, Modifier.weight(1f), textAlign = TextAlign.End, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}
