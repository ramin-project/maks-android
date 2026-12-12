package ir.ramin.maks.data

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable

object AppCatalog {
    data class AppEntry(val pkg: String, val label: String, val priority: Boolean)

    /** Social apps pinned at the top (and pre-enabled on first launch when installed). */
    val PRIORITY: List<Pair<String, String>> = listOf(
        "com.instagram.android" to "اینستاگرام",
        "com.google.android.youtube" to "یوتیوب",
        "org.telegram.messenger" to "تلگرام",
        "org.telegram.messenger.web" to "تلگرام",
        "org.thunderdog.challegram" to "تلگرام X",
        "com.whatsapp" to "واتس‌اپ",
        "com.whatsapp.w4b" to "واتس‌اپ بیزنس",
        "ir.nasim" to "بله",
        "app.rbmain.a" to "روبیکا",
        "ir.resaneh1.iptv" to "روبیکا"
    )

    private val priorityOrder = PRIORITY.map { it.first }

    fun persianName(pkg: String): String? = PRIORITY.firstOrNull { it.first == pkg }?.second
    fun isPriority(pkg: String) = pkg in priorityOrder

    fun label(ctx: Context, pkg: String): String {
        persianName(pkg)?.let { return it }
        return try {
            val pm = ctx.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
        } catch (e: Exception) {
            pkg
        }
    }

    fun icon(ctx: Context, pkg: String): Drawable? =
        try { ctx.packageManager.getApplicationIcon(pkg) } catch (e: Exception) { null }

    fun isInstalled(ctx: Context, pkg: String): Boolean =
        try { ctx.packageManager.getLaunchIntentForPackage(pkg) != null } catch (e: Exception) { false }

    /** First launch: protect the installed social apps automatically. */
    fun ensureDefaults(ctx: Context) {
        val prefs = Prefs(ctx)
        if (prefs.initialized) return
        val installed = priorityOrder.filter { isInstalled(ctx, it) }.toSet()
        prefs.protectedPackages = installed
        prefs.initialized = true
    }

    @Suppress("DEPRECATION")
    fun launchableApps(ctx: Context): List<AppEntry> {
        val pm = ctx.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val seen = HashSet<String>()
        val out = ArrayList<AppEntry>()
        for (ri in pm.queryIntentActivities(intent, 0)) {
            val p = ri.activityInfo?.packageName ?: continue
            if (p == ctx.packageName || !seen.add(p)) continue
            val label = persianName(p) ?: ri.loadLabel(pm).toString()
            out.add(AppEntry(p, label, isPriority(p)))
        }
        return out.sortedWith(
            compareBy<AppEntry>({ if (it.priority) priorityOrder.indexOf(it.pkg) else Int.MAX_VALUE }, { it.label.lowercase() })
        )
    }
}
