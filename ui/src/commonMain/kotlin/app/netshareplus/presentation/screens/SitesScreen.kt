package app.netshareplus.presentation.screens

import app.netshareplus.presentation.LocalPlatform
import app.netshareplus.ui.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.netshareplus.domain.model.ShareState
import app.netshareplus.domain.model.SiteSort
import app.netshareplus.domain.model.SiteUsage
import app.netshareplus.domain.model.toSites
import app.netshareplus.presentation.screens.components.FrostCard
import app.netshareplus.presentation.screens.components.Muted
import app.netshareplus.presentation.screens.components.PulsingDot
import app.netshareplus.presentation.screens.components.Segmented
import app.netshareplus.presentation.theme.StatusOnline
import app.netshareplus.presentation.viewmodels.SitesViewModel
import app.netshareplus.util.toReadableSize
import org.koin.compose.viewmodel.koinViewModel

private const val ROWS = 50

@Composable
fun SitesScreen(viewModel: SitesViewModel = koinViewModel()) {
    val platform = LocalPlatform.current
    val share by viewModel.share.collectAsState()
    val domains by viewModel.sites.collectAsState()
    var sort by rememberSaveable { mutableIntStateOf(0) }
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val sites = remember(domains, sort) { domains.toSites(SiteSort.entries[sort]) }

    val list = rememberLazyListState()
    // The list holds on to its first visible row, which would hide rows that arrive above it.
    // A reader at the top stays at the top; one who has scrolled down is left where they are.
    remember(sites) {
        Snapshot.withoutReadObservation { if (!list.canScrollBackward) list.requestScrollToItem(0) }
    }
    // Counts only: site names never go into the log.
    LaunchedEffect(sites.size, sort) { platform.log("ui: sites list ${sites.size} rows, sort ${SiteSort.entries[sort]}") }
    LaunchedEffect(list.firstVisibleItemIndex) { platform.log("ui: sites list scrolled to row ${list.firstVisibleItemIndex}") }

    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text(stringResource(Res.string.nav_sites), fontSize = 22.sp, fontWeight = FontWeight.Bold)
        if (sites.isNotEmpty()) TextButton(onClick = viewModel::clear) { Text(stringResource(Res.string.clear)) }
    }
    if (sites.isEmpty()) {
        FrostCard {
            Text(stringResource(Res.string.sites_empty), fontWeight = FontWeight.Bold)
            Muted(stringResource(if (share is ShareState.On) Res.string.sites_waiting else Res.string.sites_start))
        }
        return
    }
    val total = sites.sumOf { it.bytes }
    val connections = sites.sumOf { it.connections }
    Muted(
        stringResource(
            Res.string.sites_summary,
            total.toReadableSize(),
            pluralStringResource(Res.plurals.site_count, sites.size, sites.size),
            pluralStringResource(Res.plurals.connection_count, connections, connections),
        ),
    )
    Segmented(
        listOf(stringResource(Res.string.sort_data), stringResource(Res.string.sort_connections), stringResource(Res.string.sort_recent)),
        sort,
    ) { sort = it }
    LazyColumn(Modifier.fillMaxSize(), state = list, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(sites.take(ROWS), key = { it.name }) { site ->
            SiteRow(site, total, open == site.name) { open = if (open == site.name) null else site.name }
        }
    }
}

@Composable
private fun SiteRow(site: SiteUsage, total: Long, expanded: Boolean, onClick: () -> Unit) {
    FrostCard(Modifier.clickable(onClick = onClick)) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
            if (site.active > 0) PulsingDot(StatusOnline)
            Text(site.name, Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(site.bytes.toReadableSize(), fontWeight = FontWeight.Bold)
        }
        val count = pluralStringResource(Res.plurals.connection_count, site.connections, site.connections)
        Muted(if (site.active > 0) stringResource(Res.string.site_active, count, site.active) else count)
        LinearProgressIndicator(
            { site.bytes.toFloat() / total.coerceAtLeast(1) },
            Modifier.fillMaxWidth().padding(top = 6.dp),
        )
        if (!expanded) return@FrostCard
        Column(Modifier.padding(top = 8.dp), Arrangement.spacedBy(4.dp)) {
            site.domains.take(ROWS).forEach {
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                    Muted(it.domain, Modifier.weight(1f))
                    Muted(it.bytes.toReadableSize())
                }
            }
            Muted(stringResource(Res.string.site_devices, site.devices.joinToString()), Modifier.padding(top = 6.dp))
        }
    }
}
