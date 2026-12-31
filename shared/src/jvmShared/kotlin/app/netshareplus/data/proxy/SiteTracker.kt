package app.netshareplus.data.proxy

import app.netshareplus.domain.model.DomainUsage
import app.netshareplus.domain.model.SiteNames
import java.util.concurrent.ConcurrentHashMap

/** Counts traffic per domain. Kept in memory only and gone when sharing stops. */
class SiteTracker {
    private class Counter {
        var bytes = 0L
        var connections = 0
        var active = 0
        var lastSeen = 0L
        val devices = mutableSetOf<String>()
    }

    private val counters = ConcurrentHashMap<String, Counter>()

    /** One connection. Its domain may only be known after the first bytes, so bytes wait until then. */
    inner class Visit(private val device: String) {
        private var counter: Counter? = null
        private var waiting = 0L
        private var closed = false

        val named get() = synchronized(this@SiteTracker) { counter != null }

        fun name(domain: String) = synchronized(this@SiteTracker) {
            if (counter != null || closed) return
            // A limit, so a device cannot fill the memory with made-up names.
            val key = if (counters.containsKey(domain) || counters.size < MAX) domain else SiteNames.UNNAMED
            counter = counters.getOrPut(key) { Counter() }.also {
                it.connections++
                it.active++
                it.bytes += waiting
                it.devices += device
                it.lastSeen = System.currentTimeMillis()
            }
        }

        fun add(count: Long) = synchronized(this@SiteTracker) {
            val target = counter
            if (target == null) {
                waiting += count
            } else {
                target.bytes += count
                target.lastSeen = System.currentTimeMillis()
            }
        }

        fun close(fallback: String) = synchronized(this@SiteTracker) {
            name(fallback)
            if (!closed) counter?.let { it.active-- }
            closed = true
        }
    }

    fun snapshot(): List<DomainUsage> = synchronized(this) {
        counters.map { (domain, it) ->
            DomainUsage(domain, it.bytes, it.connections, it.active, it.lastSeen, it.devices.toSet())
        }
    }

    @Synchronized
    fun clear() = counters.clear()

    private companion object {
        const val MAX = 2000
    }
}
