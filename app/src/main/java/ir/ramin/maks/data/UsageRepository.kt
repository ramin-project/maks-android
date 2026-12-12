package ir.ramin.maks.data

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import ir.ramin.maks.core.DayKey
import ir.ramin.maks.core.UsageCalculator
import ir.ramin.maks.core.UsageEventLite
import ir.ramin.maks.util.Permissions

/** Reads accurate foreground time from UsageStatsManager.queryEvents(). */
class UsageRepository(private val context: Context) {

    fun foreground(start: Long, end: Long): Map<String, Long> {
        if (!Permissions.hasUsageAccess(context)) return emptyMap()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return emptyMap()
        val list = ArrayList<UsageEventLite>()
        try {
            val events = usm.queryEvents(start, end)
            val e = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(e)
                when (e.eventType) {
                    UsageCalculator.RESUMED, UsageCalculator.PAUSED, UsageCalculator.SCREEN_OFF,
                    UsageCalculator.STOPPED, UsageCalculator.SHUTDOWN ->
                        list.add(UsageEventLite(e.timeStamp, e.packageName ?: "", e.eventType, e.className))
                }
            }
        } catch (ex: Exception) {
            return emptyMap()
        }
        return UsageCalculator.foregroundTime(list, start, end)
    }

    fun today(now: Long = System.currentTimeMillis()) = foreground(DayKey.startOfDay(now), now)

    fun lastDays(days: Int, now: Long = System.currentTimeMillis()) =
        foreground(DayKey.startOfDayDaysAgo(now, days - 1), now)
}
