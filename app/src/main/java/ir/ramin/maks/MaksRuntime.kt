package ir.ramin.maks

import android.os.SystemClock
import ir.ramin.maks.core.UnlockStateManager

/** In-process state shared by the monitor service and the pause screen. */
object MaksRuntime {
    private const val LAUNCH_WINDOW_MS = 1_500L

    val unlocks = UnlockStateManager()

    @Volatile var pauseVisible = false
    @Volatile var pausePackage: String? = null
    @Volatile private var requestedAt = 0L

    fun markPauseRequested(pkg: String) {
        pausePackage = pkg
        requestedAt = SystemClock.elapsedRealtime()
    }

    fun clearPauseRequest() {
        requestedAt = 0L
    }

    /** True while the pause screen is open (or being opened). [pkg] = null means "for any app". */
    fun isPauseShowing(pkg: String?): Boolean {
        val launching = requestedAt != 0L && SystemClock.elapsedRealtime() - requestedAt < LAUNCH_WINDOW_MS
        return (pauseVisible || launching) && (pkg == null || pkg == pausePackage)
    }

    /** The user waited out the countdown and chose to enter. */
    fun onEnter(pkg: String, sessionMinutes: Int) {
        unlocks.unlock(pkg, sessionMinutes, System.currentTimeMillis())
    }
}
