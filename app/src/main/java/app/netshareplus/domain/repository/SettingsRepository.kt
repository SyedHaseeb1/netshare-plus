package app.netshareplus.domain.repository

import app.netshareplus.domain.model.Palette
import app.netshareplus.domain.model.Option
import app.netshareplus.domain.model.ThemeMode
import kotlinx.coroutines.flow.StateFlow

interface SettingsRepository {
    val themeMode: StateFlow<ThemeMode>
    val palette: StateFlow<Palette>
    val options: StateFlow<Set<Option>>
    fun setThemeMode(mode: ThemeMode)
    fun setPalette(palette: Palette)
    fun setOption(option: Option, enabled: Boolean)
}
