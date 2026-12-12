package ir.ramin.maks.core

/** What the monitor should show. */
enum class PauseReason { OPEN, SESSION_END }
data class PauseRequest(val pkg: String, val reason: PauseReason)

/**
 * Pure decision logic of the monitor: feed it UsageStats "resumed" events and it says
 * when a protected app has just come to the foreground while locked.
 * Our own app, system UI and keyboards are invisible to it; launchers count as a normal
 * (unprotected) app so that going Home registers as "leaving".
 */
class ForegroundTracker(
    private val unlocks: UnlockStateManager,
    private val isProtected: (String) -> Boolean,
    private val isIgnored: (String) -> Boolean
) {
    var current: String? = null
        private set

    /** Processes events in time order; returns a pause to show, if any. */
    fun process(events: List<UsageEventLite>, now: Long, pauseShowing: (String) -> Boolean): PauseRequest? {
        var candidate: String? = null
        for (e in events.sortedBy { it.time }) {
            if (e.type != UsageCalculator.RESUMED) continue
            if (isIgnored(e.pkg)) continue
            val prev = current
            if (prev == e.pkg) continue
            if (prev != null) unlocks.onLeft(prev, e.time)
            current = e.pkg
            unlocks.onReturned(e.pkg, e.time)
            candidate = e.pkg
        }
        val c = candidate
        if (c != null && c == current && isProtected(c) && !pauseShowing(c) && !unlocks.isUnlocked(c, now)) {
            return PauseRequest(c, PauseReason.OPEN)
        }
        return null
    }

    /** Call regularly: ends a timed session while the user is still inside the app. */
    fun checkSessionEnd(now: Long, pauseShowing: (String) -> Boolean): PauseRequest? {
        val c = current ?: return null
        if (!isProtected(c)) return null
        if (unlocks.sessionEnded(c, now) && !pauseShowing(c)) return PauseRequest(c, PauseReason.SESSION_END)
        return null
    }

    /** Screen turned off: counts as leaving the current app. */
    fun onScreenOff(now: Long) {
        current?.let { unlocks.onLeft(it, now) }
        current = null
    }
}
