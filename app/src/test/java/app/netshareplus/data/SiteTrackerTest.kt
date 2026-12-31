package app.netshareplus.data

import app.netshareplus.data.proxy.SiteTracker
import app.netshareplus.domain.model.SiteSort
import app.netshareplus.domain.model.toSites
import org.junit.Assert.assertEquals
import org.junit.Test

class SiteTrackerTest {
    @Test
    fun countsAndGroupsBySite() {
        val tracker = SiteTracker()
        val video = tracker.Visit("a")
        video.add(10) // arrives before the name is known
        video.name("r3.googlevideo.com")
        video.add(90)
        video.close("1.2.3.4")
        tracker.Visit("b").apply { name("www.youtube.com"); add(5) }
        tracker.Visit("b").close("8.8.4.4")
        tracker.Visit("a").close("shop.example.com.pk")

        val sites = tracker.snapshot().toSites(SiteSort.Data)
        assertEquals(listOf("YouTube", "Other", "example.com.pk").toSet(), sites.map { it.name }.toSet())
        val youtube = sites.first()
        assertEquals("YouTube", youtube.name)
        assertEquals(105, youtube.bytes)
        assertEquals(2, youtube.connections)
        assertEquals(1, youtube.active)
        assertEquals(setOf("a", "b"), youtube.devices)
    }
}
