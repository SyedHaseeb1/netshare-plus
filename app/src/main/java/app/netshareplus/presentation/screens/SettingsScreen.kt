package app.netshareplus.presentation.screens

import app.netshareplus.presentation.helpers.subtitle
import app.netshareplus.presentation.helpers.title
import app.netshareplus.presentation.helpers.label
import app.netshareplus.BuildConfig
import app.netshareplus.R
import androidx.compose.ui.res.stringResource
import app.netshareplus.domain.model.Palette
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.netshareplus.domain.model.Option
import app.netshareplus.domain.model.ThemeMode
import app.netshareplus.presentation.screens.components.FrostCard
import app.netshareplus.presentation.screens.components.Muted
import app.netshareplus.presentation.screens.components.Segmented
import app.netshareplus.presentation.viewmodels.SettingsViewModel
import org.koin.androidx.compose.koinViewModel

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = koinViewModel()) {
    val mode by viewModel.themeMode.collectAsState()
    val options by viewModel.options.collectAsState()
    val palette by viewModel.palette.collectAsState()
    Text(stringResource(R.string.nav_settings), fontSize = 30.sp, fontWeight = FontWeight.Bold)
    FrostCard {
        Text(stringResource(R.string.theme), Modifier.padding(bottom = 10.dp), fontWeight = FontWeight.Bold)
        Segmented(ThemeMode.entries.map { stringResource(it.label()) }, mode.ordinal) { viewModel.setThemeMode(ThemeMode.entries[it]) }
        Text(stringResource(R.string.colour), Modifier.padding(top = 16.dp, bottom = 10.dp), fontWeight = FontWeight.Bold)
        Segmented(Palette.entries.map { stringResource(it.label()) }, palette.ordinal) { viewModel.setPalette(Palette.entries[it]) }
    }
    FrostCard {
        Option.entries.forEach { option ->
            Toggle(stringResource(option.title()), stringResource(option.subtitle()), option in options) { viewModel.setOption(option, it) }
        }
        Muted(stringResource(R.string.settings_note))
    }
    FrostCard {
        Text(stringResource(R.string.version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE), fontWeight = FontWeight.Bold)
        Muted(stringResource(R.string.built_at, BuildConfig.BUILD_TIME))
    }
}

@Composable
private fun Toggle(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold)
            Muted(subtitle)
        }
        Switch(checked, onChange)
    }
}
