package ir.ramin.maks.core

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

object DayKey {
    fun of(millis: Long, tz: TimeZone = TimeZone.getDefault()): String {
        val c = Calendar.getInstance(tz)
        c.timeInMillis = millis
        return String.format(Locale.US, "%04d%02d%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
    }

    fun startOfDay(millis: Long, tz: TimeZone = TimeZone.getDefault()): Long = startOfDayDaysAgo(millis, 0, tz)

    fun startOfDayDaysAgo(millis: Long, days: Int, tz: TimeZone = TimeZone.getDefault()): Long {
        val c = Calendar.getInstance(tz)
        c.timeInMillis = millis
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        c.add(Calendar.DAY_OF_YEAR, -days)
        return c.timeInMillis
    }
}
