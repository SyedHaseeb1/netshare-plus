package app.netshareplus.di

import app.netshareplus.presentation.viewmodels.SitesViewModel
import app.netshareplus.data.AndroidVpnRepository
import app.netshareplus.data.PrefsSettingsRepository
import app.netshareplus.data.client.AndroidClientRepository
import app.netshareplus.data.client.NetShareWifi
import app.netshareplus.data.share.AndroidSharingRepository
import app.netshareplus.domain.repository.ClientRepository
import app.netshareplus.domain.repository.SettingsRepository
import app.netshareplus.domain.repository.SharingRepository
import app.netshareplus.domain.repository.VpnRepository
import app.netshareplus.presentation.viewmodels.DevicesViewModel
import app.netshareplus.presentation.viewmodels.HomeViewModel
import app.netshareplus.presentation.viewmodels.MainViewModel
import app.netshareplus.presentation.viewmodels.SettingsViewModel
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

private val dataModule = module {
    singleOf(::PrefsSettingsRepository) bind SettingsRepository::class
    singleOf(::AndroidVpnRepository) bind VpnRepository::class
    singleOf(::AndroidSharingRepository) bind SharingRepository::class
    singleOf(::AndroidClientRepository) bind ClientRepository::class
    singleOf(::NetShareWifi)
}

private val presentationModule = module {
    viewModelOf(::MainViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::DevicesViewModel)
    viewModelOf(::SitesViewModel)
    viewModelOf(::SettingsViewModel)
}

val appModules = listOf(dataModule, presentationModule)
