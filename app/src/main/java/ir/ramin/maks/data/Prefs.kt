package ir.ramin.maks.data

import android.content.Context
import android.content.SharedPreferences
import ir.ramin.maks.core.DayKey
import org.json.JSONArray

class Prefs(context: Context) {
    val sp: SharedPreferences = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    var initialized: Boolean
        get() = sp.getBoolean(K_INIT, false)
        set(v) { sp.edit().putBoolean(K_INIT, v).apply() }

    var protectedPackages: Set<String>
        get() = sp.getStringSet(K_PROTECTED, null)?.toSet() ?: emptySet()
        set(v) { sp.edit().putStringSet(K_PROTECTED, HashSet(v)).apply() }

    var monitoringEnabled: Boolean
        get() = sp.getBoolean(K_MONITOR, true)
        set(v) { sp.edit().putBoolean(K_MONITOR, v).apply() }

    var notifAsked: Boolean
        get() = sp.getBoolean(K_NOTIF_ASKED, false)
        set(v) { sp.edit().putBoolean(K_NOTIF_ASKED, v).apply() }

    var pauseSeconds: Int
        get() = sp.getInt(K_PAUSE, DEFAULT_PAUSE_SECONDS)
        set(v) { sp.edit().putInt(K_PAUSE, v).apply() }

    var sessionMinutes: Int
        get() = sp.getInt(K_SESSION, DEFAULT_SESSION_MINUTES)
        set(v) { sp.edit().putInt(K_SESSION, v).apply() }

    var customMessages: List<String>
        get() {
            val raw = sp.getString(K_CUSTOM, null) ?: return emptyList()
            return try {
                val a = JSONArray(raw)
                List(a.length()) { a.getString(it) }
            } catch (e: Exception) {
                emptyList()
            }
        }
        set(v) { sp.edit().putString(K_CUSTOM, JSONArray(v).toString()).apply() }

    var messageBag: String?
        get() = sp.getString(K_BAG, null)
        set(v) { sp.edit().putString(K_BAG, v).apply() }

    var lastMessageIndex: Int
        get() = sp.getInt(K_LAST_MSG, -1)
        set(v) { sp.edit().putInt(K_LAST_MSG, v).apply() }

    fun setProtected(pkg: String, on: Boolean) {
        protectedPackages = if (on) protectedPackages + pkg else protectedPackages - pkg
    }

    fun resistedOn(day: String): Int = sp.getInt(P_RESISTED + day, 0)
    fun enteredOn(day: String): Int = sp.getInt(P_ENTERED + day, 0)

    fun incResisted(now: Long = System.currentTimeMillis()) = inc(P_RESISTED + DayKey.of(now))
    fun incEntered(now: Long = System.currentTimeMillis()) = inc(P_ENTERED + DayKey.of(now))

    private fun inc(key: String) {
        sp.edit().putInt(key, sp.getInt(key, 0) + 1).apply()
    }

    fun clearResistStats() {
        val e = sp.edit()
        sp.all.keys.filter { it.startsWith(P_RESISTED) || it.startsWith(P_ENTERED) }.forEach { e.remove(it) }
        e.apply()
    }

    companion object {
        const val FILE = "maks"
        private const val K_INIT = "initialized"
        private const val K_PROTECTED = "protected_packages"
        private const val K_MONITOR = "monitoring_enabled"
        private const val K_NOTIF_ASKED = "notif_asked"
        private const val K_PAUSE = "pause_seconds"
        private const val K_SESSION = "session_minutes"
        private const val K_CUSTOM = "custom_messages"
        private const val K_BAG = "message_bag"
        private const val K_LAST_MSG = "last_message"
        private const val P_RESISTED = "resisted_"
        private const val P_ENTERED = "entered_"

        const val DEFAULT_PAUSE_SECONDS = 15
        const val DEFAULT_SESSION_MINUTES = 10
        val PAUSE_OPTIONS = listOf(10, 15, 30, 45, 60)
        val SESSION_OPTIONS = listOf(0, 5, 10, 15, 20, 30)
    }
}
