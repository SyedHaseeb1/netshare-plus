package app.netshareplus.domain

import app.netshareplus.domain.model.bandOf
import app.netshareplus.domain.model.channelOf
import org.junit.Assert.assertEquals
import org.junit.Test

class LinkInfoTest {
    @Test
    fun namesBandsAndChannels() {
        assertEquals("2.4 GHz" to 6, bandOf(2437) to channelOf(2437))
        assertEquals("5 GHz" to 157, bandOf(5785) to channelOf(5785))
    }
}
