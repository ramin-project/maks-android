package ir.ramin.maks.core

import org.junit.Assert.assertEquals
import org.junit.Test

class PersianFormatTest {
    @Test fun digits() {
        assertEquals("۲۰۲۶", PersianFormat.digits("2026"))
        assertEquals("نسخه ۱.۰.۰", PersianFormat.digits("نسخه 1.0.0"))
        assertEquals("۱۵", PersianFormat.num(15))
    }

    @Test fun durations() {
        assertEquals("کمتر از ۱ دقیقه", PersianFormat.duration(0))
        assertEquals("کمتر از ۱ دقیقه", PersianFormat.duration(59_999))
        assertEquals("۴۲ دقیقه", PersianFormat.duration(42 * 60_000L))
        assertEquals("۱ ساعت", PersianFormat.duration(60 * 60_000L))
        assertEquals("۱ ساعت و ۲۰ دقیقه", PersianFormat.duration(80 * 60_000L + 30_000L))
        assertEquals("کمتر از ۱ دقیقه", PersianFormat.duration(-5))
    }

    @Test fun countdownSeconds() {
        assertEquals(15, PersianFormat.secondsLeft(15_000))
        assertEquals(15, PersianFormat.secondsLeft(14_001))
        assertEquals(1, PersianFormat.secondsLeft(1))
        assertEquals(0, PersianFormat.secondsLeft(0))
    }

    @Test fun messageTemplate() {
        assertEquals("۱۵ ثانیه صبر کن و فکر کن: این اسکرول کردن نیم ساعت دیگه هم مهمه؟", Messages.render(Messages.DEFAULTS[4], 15))
        assertEquals(10, Messages.DEFAULTS.size)
    }
}
