package app.netshareplus.presentation.viewmodels

import androidx.lifecycle.ViewModel
import app.netshareplus.domain.repository.SharingRepository

class SitesViewModel(private val sharing: SharingRepository) : ViewModel() {
    val share = sharing.state
    val sites = sharing.sites

    fun clear() = sharing.clearSites()
}
