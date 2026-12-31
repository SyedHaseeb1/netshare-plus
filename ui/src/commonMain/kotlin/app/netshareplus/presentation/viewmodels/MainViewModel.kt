package app.netshareplus.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.netshareplus.domain.model.Option
import app.netshareplus.domain.model.ShareState
import app.netshareplus.domain.repository.SettingsRepository
import app.netshareplus.domain.repository.SharingRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class MainViewModel(settings: SettingsRepository, sharing: SharingRepository) : ViewModel() {
    val themeMode = settings.themeMode
    val palette = settings.palette

    val keepScreenOn = combine(settings.options, sharing.state) { options, state ->
        Option.KeepScreenAwake in options && state is ShareState.On
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
}
