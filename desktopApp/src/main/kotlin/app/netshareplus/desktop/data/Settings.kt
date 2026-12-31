package app.netshareplus.desktop.data

import app.netshareplus.domain.model.CustomHotspot
import app.netshareplus.domain.model.Option
import app.netshareplus.domain.model.Palette
import app.netshareplus.domain.model.ThemeMode
import app.netshareplus.domain.repository.SettingsRepository
import java.util.prefs.Preferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What is remembered between starts. */
class Settings(private val store: Preferences = Preferences.userRoot().node("app/netshareplus")) : SettingsRepository {
    private val _themeMode = MutableStateFlow(
        ThemeMode.entries.firstOrNull { it.name == store.get("theme", null) } ?: ThemeMode.Light,
    )
    override val themeMode = _themeMode.asStateFlow()

    private val _palette = MutableStateFlow(
        Palette.entries.firstOrNull { it.name == store.get("palette", null) } ?: Palette.Violet,
    )
    override val palette = _palette.asStateFlow()

    // The Android switches (Wi-Fi band, screen awake) have no meaning on a computer.
    override val options = MutableStateFlow(emptySet<Option>()).asStateFlow()

    private val _customHotspot = MutableStateFlow(
        CustomHotspot(store.get("hotspotName", ""), store.get("hotspotPassword", "")),
    )
    override val customHotspot = _customHotspot.asStateFlow()

    override fun setCustomHotspot(value: CustomHotspot) {
        store.put("hotspotName", value.name)
        store.put("hotspotPassword", value.password)
        _customHotspot.value = value
    }

    override fun setThemeMode(mode: ThemeMode) {
        store.put("theme", mode.name)
        _themeMode.value = mode
    }

    override fun setPalette(palette: Palette) {
        store.put("palette", palette.name)
        _palette.value = palette
    }

    override fun setOption(option: Option, enabled: Boolean) = Unit

    fun text(key: String): String = store.get(key, "")

    fun setText(key: String, value: String) = store.put(key, value)

    /** A value made once and reused, so that devices can rejoin. */
    fun saved(key: String, make: () -> String): String =
        store.get(key, null) ?: make().also { store.put(key, it) }
}
