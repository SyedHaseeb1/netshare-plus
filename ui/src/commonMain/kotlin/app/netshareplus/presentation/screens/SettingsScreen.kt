package app.netshareplus.presentation.screens

import app.netshareplus.presentation.LocalPlatform
import app.netshareplus.ui.*
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.Button
import app.netshareplus.presentation.screens.components.SoftField
import app.netshareplus.domain.model.CustomHotspot
import app.netshareplus.presentation.helpers.subtitle
import app.netshareplus.presentation.helpers.title
import app.netshareplus.presentation.helpers.label
import org.jetbrains.compose.resources.stringResource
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
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = koinViewModel()) {
    val mode by viewModel.themeMode.collectAsState()
    val options by viewModel.options.collectAsState()
    val palette by viewModel.palette.collectAsState()
    Text(stringResource(Res.string.nav_settings), fontSize = 22.sp, fontWeight = FontWeight.Bold)
    FrostCard {
        Text(stringResource(Res.string.theme), Modifier.padding(bottom = 8.dp), fontWeight = FontWeight.Bold)
        Segmented(ThemeMode.entries.map { stringResource(it.label()) }, mode.ordinal) { viewModel.setThemeMode(ThemeMode.entries[it]) }
        Text(stringResource(Res.string.colour), Modifier.padding(top = 10.dp, bottom = 8.dp), fontWeight = FontWeight.Bold)
        Segmented(Palette.entries.map { stringResource(it.label()) }, palette.ordinal) { viewModel.setPalette(Palette.entries[it]) }
    }
    val saved by viewModel.customHotspot.collectAsState()
    HotspotCard(saved, viewModel::setCustomHotspot)
    val platform = LocalPlatform.current
    if (platform.options.isNotEmpty()) FrostCard {
        platform.options.forEach { option ->
            Toggle(stringResource(option.title()), stringResource(option.subtitle()), option in options) { viewModel.setOption(option, it) }
        }
        Muted(stringResource(Res.string.settings_note))
    }
    FrostCard {
        Text(stringResource(Res.string.version, platform.versionName, platform.versionCode), fontWeight = FontWeight.Bold)
        Muted(stringResource(Res.string.built_at, platform.buildTime))
    }
}

@Composable
private fun Toggle(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Muted(subtitle)
        }
        Switch(checked, onChange, Modifier.scale(0.8f))
    }
}

/** Typing changes a draft; nothing is stored until Save is tapped. */
@Composable
private fun HotspotCard(saved: CustomHotspot, onSave: (CustomHotspot) -> Unit) {
    var name by rememberSaveable(saved.name) { mutableStateOf(saved.name) }
    var password by rememberSaveable(saved.password) { mutableStateOf(saved.password) }
    val draft = CustomHotspot(name, password)
    val badPassword = password.isNotEmpty() && !draft.passwordIsValid
    val focus = LocalFocusManager.current
    FrostCard {
        Text(stringResource(Res.string.hotspot_title), fontWeight = FontWeight.Bold)
        SoftField(
            value = name,
            onValueChange = { name = it.take(CustomHotspot.MAX_NAME) },
            placeholder = stringResource(Res.string.hotspot_name),
            modifier = Modifier.padding(top = 8.dp),
            prefix = CustomHotspot.PREFIX,
            error = if (draft.nameIsValid) null else stringResource(Res.string.hotspot_name_error),
        )
        SoftField(
            value = password,
            onValueChange = { password = it.take(63) },
            placeholder = stringResource(Res.string.hotspot_password),
            modifier = Modifier.padding(vertical = 8.dp),
            error = if (badPassword) stringResource(Res.string.hotspot_password_error) else null,
        )
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Muted(stringResource(Res.string.hotspot_hint), Modifier.weight(1f))
            Button(
                onClick = {
                    focus.clearFocus()
                    onSave(draft)
                },
                enabled = draft != saved && draft.nameIsValid && !badPassword,
            ) { Text(stringResource(Res.string.save)) }
        }
    }
}
