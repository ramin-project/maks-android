package ir.ramin.maks.core

import kotlin.math.max
import kotlin.math.min

data class UsageEventLite(val time: Long, val pkg: String, val type: Int, val className: String? = null)

/** Computes real foreground time per package from UsageEvents (resume/pause pairs). */
object UsageCalculator {
    const val RESUMED = 1          // ACTIVITY_RESUMED / MOVE_TO_FOREGROUND
    const val PAUSED = 2           // ACTIVITY_PAUSED / MOVE_TO_BACKGROUND
    const val SCREEN_OFF = 16      // SCREEN_NON_INTERACTIVE
    const val STOPPED = 23         // ACTIVITY_STOPPED
    const val SHUTDOWN = 26        // DEVICE_SHUTDOWN

    fun foregroundTime(events: List<UsageEventLite>, start: Long, end: Long): Map<String, Long> {
        val totals = HashMap<String, Long>()
        val openSince = HashMap<String, Long>()
        val openClasses = HashMap<String, MutableSet<String>>()
        val seen = HashSet<String>()
        var anyBoundary = false

        fun add(p: String, from: Long, to: Long) {
            val a = max(from, start)
            val b = min(to, end)
            if (b > a) totals[p] = (totals[p] ?: 0L) + (b - a)
        }
        fun close(p: String, at: Long) {
            val s = openSince.remove(p) ?: return
            openClasses.remove(p)
            add(p, s, at)
        }
        fun closeAll(at: Long, except: String? = null) {
            for (p in openSince.keys.toList()) if (p != except) close(p, at)
        }

        for (e in events.sortedBy { it.time }) {
            if (e.time > end) break
            val cls = e.className ?: ""
            when (e.type) {
                RESUMED -> {
                    closeAll(e.time, except = e.pkg)
                    if (!openSince.containsKey(e.pkg)) openSince[e.pkg] = e.time
                    openClasses.getOrPut(e.pkg) { HashSet() }.add(cls)
                    anyBoundary = true
                }
                PAUSED, STOPPED -> {
                    val set = openClasses[e.pkg]
                    if (set != null) {
                        set.remove(cls)
                        if (set.isEmpty()) close(e.pkg, e.time)
                    } else if (e.type == PAUSED && !anyBoundary && e.pkg !in seen) {
                        // Already in the foreground when the range started.
                        add(e.pkg, start, e.time)
                        anyBoundary = true
                    }
                }
                SCREEN_OFF, SHUTDOWN -> {
                    closeAll(e.time)
                    anyBoundary = true
                }
            }
            seen.add(e.pkg)
        }
        closeAll(end)
        return totals
    }
}
