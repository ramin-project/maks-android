package ir.ramin.maks.core

/**
 * Per-package unlock state.
 * - sessionMinutes > 0: unlocked until now + minutes (leaving the app does not end it).
 * - sessionMinutes == 0 ("until leaving the app"): ends once the user has been away
 *   for at least [leaveGraceMs], so a quick notification-shade pull does not re-lock.
 */
class UnlockStateManager(private val leaveGraceMs: Long = 5_000L) {

    private class Entry(val until: Long, val untilExit: Boolean)

    private val unlocked = HashMap<String, Entry>()
    private val leftAt = HashMap<String, Long>()

    /** Returns the time the unlock ends ([Long.MAX_VALUE] for "until leaving"). */
    @Synchronized
    fun unlock(pkg: String, sessionMinutes: Int, now: Long): Long {
        val untilExit = sessionMinutes <= 0
        val until = if (untilExit) Long.MAX_VALUE else now + sessionMinutes * 60_000L
        unlocked[pkg] = Entry(until, untilExit)
        leftAt.remove(pkg)
        return until
    }

    @Synchronized
    fun isUnlocked(pkg: String, now: Long): Boolean {
        val e = unlocked[pkg] ?: return false
        if (now >= e.until) {
            unlocked.remove(pkg)
            return false
        }
        return true
    }

    @Synchronized
    fun unlockedUntil(pkg: String): Long = unlocked[pkg]?.until ?: 0L

    /** True exactly once when a timed session of [pkg] has just run out. */
    @Synchronized
    fun sessionEnded(pkg: String, now: Long): Boolean {
        val e = unlocked[pkg] ?: return false
        if (e.untilExit || now < e.until) return false
        unlocked.remove(pkg)
        return true
    }

    /** The user switched from [pkg] to another (non-transparent) app. */
    @Synchronized
    fun onLeft(pkg: String, now: Long) {
        if (unlocked.containsKey(pkg) && !leftAt.containsKey(pkg)) leftAt[pkg] = now
    }

    /** The user came back to [pkg]; ends "until leaving" unlocks after the grace period. */
    @Synchronized
    fun onReturned(pkg: String, now: Long) {
        val left = leftAt.remove(pkg) ?: return
        val e = unlocked[pkg] ?: return
        if (e.untilExit && now - left >= leaveGraceMs) unlocked.remove(pkg)
    }

    @Synchronized
    fun clear(pkg: String) {
        unlocked.remove(pkg)
        leftAt.remove(pkg)
    }
}
