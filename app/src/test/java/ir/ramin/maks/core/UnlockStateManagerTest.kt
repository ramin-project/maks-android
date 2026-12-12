package ir.ramin.maks.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UnlockStateManagerTest {
    private val ig = "com.instagram.android"

    @Test fun lockedByDefault() {
        assertFalse(UnlockStateManager().isUnlocked(ig, 1000))
    }

    @Test fun timedUnlockExpires() {
        val m = UnlockStateManager()
        val until = m.unlock(ig, 10, 0)
        assertEquals(600_000L, until)
        assertTrue(m.isUnlocked(ig, 599_999))
        assertFalse(m.isUnlocked(ig, 600_000))
    }

    @Test fun timedUnlockSurvivesLeaving() {
        val m = UnlockStateManager()
        m.unlock(ig, 5, 0)
        m.onLeft(ig, 1_000)
        m.onReturned(ig, 61_000)
        assertTrue(m.isUnlocked(ig, 61_000))
    }

    @Test fun untilExitWithGrace() {
        val m = UnlockStateManager(leaveGraceMs = 5_000)
        m.unlock(ig, 0, 0)
        assertTrue(m.isUnlocked(ig, 10_000_000))
        // quick notification-shade pull
        m.onLeft(ig, 1_000)
        m.onReturned(ig, 4_000)
        assertTrue(m.isUnlocked(ig, 4_000))
        // really left
        m.onLeft(ig, 10_000)
        m.onReturned(ig, 20_000)
        assertFalse(m.isUnlocked(ig, 20_000))
    }

    @Test fun sessionEndedFiresOnce() {
        val m = UnlockStateManager()
        m.unlock(ig, 5, 0)
        assertFalse(m.sessionEnded(ig, 299_999))
        assertTrue(m.sessionEnded(ig, 300_000))
        assertFalse(m.sessionEnded(ig, 300_001))
        m.unlock(ig, 0, 0)
        assertFalse(m.sessionEnded(ig, Long.MAX_VALUE - 1))
    }

    @Test fun packagesAreIndependent() {
        val m = UnlockStateManager()
        m.unlock(ig, 10, 0)
        assertFalse(m.isUnlocked("com.google.android.youtube", 1))
    }
}
