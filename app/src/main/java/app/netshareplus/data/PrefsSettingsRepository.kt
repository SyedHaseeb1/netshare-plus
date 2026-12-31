package app.netshareplus.data

import app.netshareplus.domain.model.CustomHotspot
import app.netshareplus.domain.model.Palette
import android.content.Context
import app.netshareplus.domain.model.Option
import app.netshareplus.domain.model.ThemeMode
import app.netshareplus.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class PrefsSettingsRepository(context: Context) : SettingsRepository {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(
        ThemeMode.entries.firstOrNull { it.name == prefs.getString("theme", null) } ?: ThemeMode.Light,
    )
    override val themeMode = _themeMode.asStateFlow()

    private val _palette = MutableStateFlow(
        Palette.entries.firstOrNull { it.name == prefs.getString("palette", null) } ?: Palette.Violet,
    )
    override val palette = _palette.asStateFlow()

    private val _options = MutableStateFlow(
        Option.entries.filter { prefs.getBoolean(it.name, it.default) }.toSet(),
    )
    override val options = _options.asStateFlow()

    private val _customHotspot = MutableStateFlow(
        CustomHotspot(prefs.getString("hotspot_name", "").orEmpty(), prefs.getString("hotspot_password", "").orEmpty()),
    )
    override val customHotspot = _customHotspot.asStateFlow()

    override fun setCustomHotspot(value: CustomHotspot) {
        prefs.edit().putString("hotspot_name", value.name).putString("hotspot_password", value.password).apply()
        _customHotspot.value = value
    }

    override fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString("theme", mode.name).apply()
        _themeMode.value = mode
    }

    override fun setPalette(palette: Palette) {
        prefs.edit().putString("palette", palette.name).apply()
        _palette.value = palette
    }

    override fun setOption(option: Option, enabled: Boolean) {
        prefs.edit().putBoolean(option.name, enabled).apply()
        _options.value = if (enabled) _options.value + option else _options.value - option
    }
}
