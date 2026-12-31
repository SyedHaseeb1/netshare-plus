package app.netshareplus.domain

import app.netshareplus.domain.model.Traffic
import org.junit.Assert.assertEquals
import org.junit.Test

class TrafficTest {
    @Test
    fun turnsTotalsIntoSpeedsAndKeepsAMinute() {
        var traffic = Traffic().next(1000, 100).next(1500, 130)
        assertEquals(500, traffic.downloadBytesPerSecond)
        assertEquals(30, traffic.uploadBytesPerSecond)
        assertEquals(listOf(1100L, 530L), traffic.history)
        repeat(100) { traffic = traffic.next(1500, 130) }
        assertEquals(Traffic.HISTORY, traffic.history.size)
        assertEquals(1500, traffic.totalDownloaded)
        assertEquals(1000, traffic.highestDownload) // the peak outlives the minute of history
        assertEquals(100, traffic.highestUpload)
    }
}
