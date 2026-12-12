package ir.ramin.maks.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ForegroundTrackerTest {
    private val ig = "com.instagram.android"
    private val launcher = "com.sec.android.app.launcher"
    private val own = "ir.ramin.maks"
    private val never = { _: String -> false }

    private fun newTracker(m: UnlockStateManager) = ForegroundTracker(
        m,
        isProtected = { it == ig },
        isIgnored = { it == own || it == "com.android.systemui" }
    )

    private fun res(t: Long, p: String) = UsageEventLite(t, p, UsageCalculator.RESUMED, "A")

    @Test fun lockedProtectedAppTriggersPause() {
        val tr = newTracker(UnlockStateManager())
        assertEquals(PauseRequest(ig, PauseReason.OPEN), tr.process(listOf(res(1000, ig)), 1100, never))
    }

    @Test fun unprotectedAppDoesNothing() {
        assertNull(newTracker(UnlockStateManager()).process(listOf(res(1000, launcher)), 1100, never))
    }

    @Test fun ownPackageAndSystemUiAreIgnored() {
        val tr = newTracker(UnlockStateManager())
        assertNull(tr.process(listOf(res(1, own), res(2, "com.android.systemui")), 10, never))
        assertNull(tr.current)
    }

    @Test fun unlockedAppIsNotPausedAgain() {
        val m = UnlockStateManager()
        val tr = newTracker(m)
        tr.process(listOf(res(1000, ig)), 1000, never)
        m.unlock(ig, 10, 2000)
        // pause screen (own package) and the app resuming again: same current app, no new pause
        assertNull(tr.process(listOf(res(2100, own), res(2200, ig)), 2300, never))
    }

    @Test fun pauseAlreadyShowingIsNotDuplicated() {
        val tr = newTracker(UnlockStateManager())
        assertNull(tr.process(listOf(res(1000, ig)), 1100) { true })
    }

    @Test fun untilExitUnlockEndsAfterGoingHome() {
        val m = UnlockStateManager(leaveGraceMs = 5_000)
        val tr = newTracker(m)
        m.unlock(ig, 0, 0)
        tr.process(listOf(res(1_000, ig)), 1_000, never)
        assertNull(tr.process(listOf(res(2_000, launcher)), 2_000, never))
        // back after 20 s -> locked again
        assertEquals(PauseRequest(ig, PauseReason.OPEN), tr.process(listOf(res(22_000, ig)), 22_000, never))
    }

    @Test fun quickReturnKeepsUntilExitUnlock() {
        val m = UnlockStateManager(leaveGraceMs = 5_000)
        val tr = newTracker(m)
        m.unlock(ig, 0, 0)
        tr.process(listOf(res(1_000, ig)), 1_000, never)
        tr.process(listOf(res(2_000, launcher)), 2_000, never)
        assertNull(tr.process(listOf(res(4_000, ig)), 4_000, never))
    }

    @Test fun timedSessionEndsWhileInsideApp() {
        val m = UnlockStateManager()
        val tr = newTracker(m)
        tr.process(listOf(res(0, ig)), 0, never)
        m.unlock(ig, 5, 1_000)
        assertNull(tr.checkSessionEnd(200_000, never))
        assertEquals(PauseRequest(ig, PauseReason.SESSION_END), tr.checkSessionEnd(301_000, never))
        assertNull(tr.checkSessionEnd(302_000, never)) // only once
    }

    @Test fun screenOffCountsAsLeaving() {
        val m = UnlockStateManager(leaveGraceMs = 5_000)
        val tr = newTracker(m)
        m.unlock(ig, 0, 0)
        tr.process(listOf(res(1_000, ig)), 1_000, never)
        tr.onScreenOff(2_000)
        assertEquals(PauseRequest(ig, PauseReason.OPEN), tr.process(listOf(res(60_000, ig)), 60_000, never))
    }

    @Test fun onlyLastAppOfABatchCounts() {
        val tr = newTracker(UnlockStateManager())
        assertNull(tr.process(listOf(res(1_000, ig), res(1_300, launcher)), 1_400, never))
    }
}
