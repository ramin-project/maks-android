package ir.ramin.maks.core

import org.junit.Assert.assertEquals
import org.junit.Test

class UsageCalculatorTest {
    private val ig = "com.instagram.android"
    private val yt = "com.google.android.youtube"
    private fun ev(t: Long, p: String, type: Int, c: String = "Main") = UsageEventLite(t, p, type, c)

    @Test fun simplePair() {
        val r = UsageCalculator.foregroundTime(listOf(ev(1_000, ig, 1), ev(5_000, ig, 2)), 0, 10_000)
        assertEquals(4_000L, r[ig])
    }

    @Test fun stillOpenAtEnd() {
        val r = UsageCalculator.foregroundTime(listOf(ev(1_000, ig, 1)), 0, 10_000)
        assertEquals(9_000L, r[ig])
    }

    @Test fun openedBeforeRangeStart() {
        val r = UsageCalculator.foregroundTime(listOf(ev(3_000, ig, 2), ev(4_000, yt, 1), ev(6_000, yt, 2)), 0, 10_000)
        assertEquals(3_000L, r[ig])
        assertEquals(2_000L, r[yt])
    }

    @Test fun screenOffCloses() {
        val r = UsageCalculator.foregroundTime(listOf(ev(0, ig, 1), ev(2_000, "android", 16)), 0, 10_000)
        assertEquals(2_000L, r[ig])
    }

    @Test fun missingPauseClosedByNextApp() {
        val r = UsageCalculator.foregroundTime(listOf(ev(0, ig, 1), ev(3_000, yt, 1), ev(4_000, yt, 2)), 0, 10_000)
        assertEquals(3_000L, r[ig])
        assertEquals(1_000L, r[yt])
    }

    @Test fun twoActivitiesSameApp() {
        val r = UsageCalculator.foregroundTime(
            listOf(ev(0, ig, 1, "A"), ev(100, ig, 1, "B"), ev(150, ig, 2, "A"), ev(1_000, ig, 2, "B"), ev(1_200, ig, 23, "A")),
            0, 10_000
        )
        assertEquals(1_000L, r[ig])
    }

    @Test fun clampsToRange() {
        val r = UsageCalculator.foregroundTime(listOf(ev(500, ig, 1), ev(20_000, ig, 2)), 1_000, 10_000)
        assertEquals(9_000L, r[ig])
    }
}
