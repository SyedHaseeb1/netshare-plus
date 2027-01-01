package app.netshareplus.desktop

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import app.netshareplus.desktop.data.Settings
import app.netshareplus.domain.model.Device
import app.netshareplus.domain.model.DomainUsage
import app.netshareplus.domain.model.ShareState
import app.netshareplus.domain.model.Traffic
import app.netshareplus.domain.repository.SharingRepository
import app.netshareplus.presentation.LocalPlatform
import app.netshareplus.presentation.Platform
import app.netshareplus.presentation.screens.SitesScreen
import app.netshareplus.presentation.viewmodels.SitesViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.MutableStateFlow

class SitesScreenTest {
    private val sharing = object : SharingRepository {
        override val state = MutableStateFlow<ShareState>(ShareState.Off)
        override val devices = MutableStateFlow(emptyList<Device>())
        override val traffic = MutableStateFlow(Traffic())
        override val sites = MutableStateFlow((1..20).map { site(it) })
        override fun clearSites() = Unit
        override fun start() = Unit
        override fun stop() = Unit
        override fun setBlocked(ip: String, blocked: Boolean) = Unit
    }

    /** The higher the number, the more data, so the higher the row. */
    private fun site(n: Int) = DomainUsage("site$n.com", n * 1000L, 1, 0, n.toLong(), setOf("phone"))

    @Test
    fun staysAtTheTopWhenASiteArrivesAboveTheFirstRow() {
        val log = mutableListOf<String>()
        val platform = object : Platform by DesktopPlatform(Settings()) {
            override fun log(message: String) { log += message }
        }
        val viewModel = SitesViewModel(sharing)
        val scene = ImageComposeScene(400, 600, Density(1f)) {
            CompositionLocalProvider(LocalPlatform provides platform) {
                Column { SitesScreen(viewModel) }
            }
        }
        var time = 0L
        fun draw() = repeat(10) { time += 100_000_000L; scene.render(time); Thread.sleep(20) }
        draw()
        sharing.sites.value += site(21)
        draw()
        scene.close()

        assertEquals("ui: sites list 21 rows, sort Data", log.last { "rows" in it })
        assertEquals("ui: sites list scrolled to row 0", log.last { "scrolled" in it })
    }
}
