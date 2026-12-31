package app.netshareplus.presentation.viewmodels

import app.netshareplus.domain.model.CustomHotspot
import app.netshareplus.domain.model.Palette
import androidx.lifecycle.ViewModel
import app.netshareplus.domain.model.Option
import app.netshareplus.domain.model.ThemeMode
import app.netshareplus.domain.repository.SettingsRepository

class SettingsViewModel(private val settings: SettingsRepository) : ViewModel() {
    val themeMode = settings.themeMode
    val palette = settings.palette
    val options = settings.options
    val customHotspot = settings.customHotspot

    fun setCustomHotspot(value: CustomHotspot) = settings.setCustomHotspot(value)

    fun setThemeMode(mode: ThemeMode) = settings.setThemeMode(mode)

    fun setPalette(palette: Palette) = settings.setPalette(palette)

    fun setOption(option: Option, enabled: Boolean) = settings.setOption(option, enabled)
}
