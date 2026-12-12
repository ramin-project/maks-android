package ir.ramin.maks.ui

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch
import ir.ramin.maks.service.MaksMonitorService
import com.google.android.material.progressindicator.LinearProgressIndicator
import ir.ramin.maks.R
import ir.ramin.maks.core.DayKey
import ir.ramin.maks.core.PersianFormat
import ir.ramin.maks.data.AppCatalog
import ir.ramin.maks.data.Prefs
import ir.ramin.maks.data.UsageRepository
import ir.ramin.maks.util.Permissions
import java.util.concurrent.Executors

class StatsFragment : Fragment(R.layout.fragment_stats) {

    private val io = Executors.newSingleThreadExecutor()
    private var showWeek = false
    private var today: Map<String, Long> = emptyMap()
    private var week: Map<String, Long> = emptyMap()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        view.findViewById<View>(R.id.step_usage).setOnClickListener { Permissions.openUsageAccess(requireContext()) }
        view.findViewById<View>(R.id.btn_app_info).setOnClickListener { Permissions.openAppInfo(requireContext()) }
        view.findViewById<View>(R.id.step_overlay).setOnClickListener { showOverlayDisclosure() }
        view.findViewById<MaterialSwitch>(R.id.switch_monitor).setOnCheckedChangeListener { btn, checked ->
            if (!btn.isPressed) return@setOnCheckedChangeListener
            val c = requireContext().applicationContext
            Prefs(c).monitoringEnabled = checked
            if (checked) MaksMonitorService.start(c) else MaksMonitorService.stop(c)
            updateMonitorTexts(checked)
        }
        view.findViewById<MaterialButtonToggleGroup>(R.id.toggle_range).addOnButtonCheckedListener { _, id, checked ->
            if (checked) {
                showWeek = id == R.id.btn_week
                renderUsage()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    override fun onDestroy() {
        io.shutdownNow()
        super.onDestroy()
    }

    private fun refresh() {
        val v = view ?: return
        val ctx = requireContext().applicationContext
        val prefs = Prefs(ctx)
        val overlay = Permissions.hasOverlay(ctx)
        val usage = Permissions.hasUsageAccess(ctx)
        val ready = overlay && usage
        v.findViewById<View>(R.id.card_setup).visibility = if (ready) View.GONE else View.VISIBLE
        v.findViewById<View>(R.id.badge_ready).visibility = if (ready) View.VISIBLE else View.GONE
        v.findViewById<View>(R.id.card_monitor).visibility = if (ready) View.VISIBLE else View.GONE
        setStatus(v.findViewById(R.id.tv_overlay_status), overlay)
        setStatus(v.findViewById(R.id.tv_usage_status), usage)
        v.findViewById<View>(R.id.restricted_hint).visibility = if (usage) View.GONE else View.VISIBLE
        val enabled = prefs.monitoringEnabled
        v.findViewById<MaterialSwitch>(R.id.switch_monitor).isChecked = enabled
        updateMonitorTexts(enabled)
        if (ready && enabled) MaksMonitorService.start(ctx)

        val day = DayKey.of(System.currentTimeMillis())
        v.findViewById<TextView>(R.id.tv_resisted).text = PersianFormat.num(prefs.resistedOn(day))
        v.findViewById<TextView>(R.id.tv_entered).text = PersianFormat.num(prefs.enteredOn(day))

        if (!usage) {
            today = emptyMap()
            week = emptyMap()
            renderUsage()
            return
        }
        io.execute {
            val now = System.currentTimeMillis()
            val repo = UsageRepository(ctx)
            val t = repo.today(now)
            val w = repo.lastDays(7, now)
            v.post {
                if (view == null) return@post
                today = t
                week = w
                renderUsage()
            }
        }
    }

    private fun setStatus(tv: TextView, ok: Boolean) {
        val ctx = tv.context
        tv.text = if (ok) "فعال ✓" else "فعال‌سازی"
        tv.setTextColor(ContextCompat.getColor(ctx, if (ok) R.color.maks_green else R.color.maks_amber))
        tv.setBackgroundResource(if (ok) R.drawable.bg_badge_green else R.drawable.bg_pill)
    }

    private fun renderUsage() {
        val v = view ?: return
        val ctx = requireContext()
        val prefs = Prefs(ctx)
        val usage = Permissions.hasUsageAccess(ctx)
        val pkgs = prefs.protectedPackages.filter { AppCatalog.isInstalled(ctx, it) }
        val tvTotal = v.findViewById<TextView>(R.id.tv_total_today)
        val tvCaption = v.findViewById<TextView>(R.id.tv_total_caption)
        val hint = v.findViewById<TextView>(R.id.tv_usage_hint)
        val list = v.findViewById<LinearLayout>(R.id.usage_list)
        val avg = v.findViewById<TextView>(R.id.tv_week_avg)
        list.removeAllViews()
        avg.visibility = View.GONE

        if (!usage) {
            tvTotal.text = "—"
            tvCaption.text = "برای دیدن زمان مصرف، «دسترسی آمار استفاده» رو فعال کن."
            hint.text = "بعد از فعال کردن دسترسی آمار استفاده، زمان دقیق هر برنامه اینجا نمایش داده می‌شه."
            hint.visibility = View.VISIBLE
            return
        }
        tvTotal.text = PersianFormat.duration(pkgs.sumOf { today[it] ?: 0L })
        tvCaption.text = "زمان کل امروز در برنامه‌های انتخاب‌شده"
        if (pkgs.isEmpty()) {
            hint.text = "هنوز برنامه‌ای انتخاب نکردی؛ از تب «برنامه‌ها» شروع کن."
            hint.visibility = View.VISIBLE
            return
        }
        hint.visibility = View.GONE
        val data = if (showWeek) week else today
        val sorted = pkgs.sortedByDescending { data[it] ?: 0L }
        val max = (sorted.maxOfOrNull { data[it] ?: 0L } ?: 0L).coerceAtLeast(1L)
        val inflater = layoutInflater
        for (p in sorted) {
            val ms = data[p] ?: 0L
            val row = inflater.inflate(R.layout.item_usage, list, false)
            row.findViewById<ImageView>(R.id.iv_icon).setImageDrawable(AppCatalog.icon(ctx, p))
            row.findViewById<TextView>(R.id.tv_name).text = AppCatalog.label(ctx, p)
            row.findViewById<TextView>(R.id.tv_time).text = if (ms <= 0L) "بدون استفاده" else PersianFormat.duration(ms)
            row.findViewById<LinearProgressIndicator>(R.id.progress).setProgressCompat((ms * 100L / max).toInt(), false)
            list.addView(row)
        }
        if (showWeek) {
            val total = pkgs.sumOf { week[it] ?: 0L }
            avg.text = "مجموع ۷ روز: " + PersianFormat.duration(total) + "  •  میانگین روزانه: " + PersianFormat.duration(total / 7L)
            avg.visibility = View.VISIBLE
        }
    }

    private fun updateMonitorTexts(enabled: Boolean) {
        val v = view ?: return
        v.findViewById<MaterialSwitch>(R.id.switch_monitor).text = if (enabled) "مکث فعال است" else "مکث متوقف شده"
        v.findViewById<TextView>(R.id.tv_monitor_hint).text =
            if (enabled) "هر وقت یکی از برنامه‌های انتخابی باز بشه، قبلش مکث می‌کنی."
            else "الان هیچ برنامه‌ای کنترل نمی‌شه. برای شروع دوباره روشنش کن."
    }

    private fun showOverlayDisclosure() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("چرا «نمایش روی برنامه‌ها»؟")
            .setMessage(
                "«مکث» فقط برای اینکه بتونه صفحه مکث رو روی برنامه‌ی انتخابی‌ات (مثلاً اینستاگرام) بیاره، به این اجازه نیاز داره.\n\n" +
                    "هیچ متنی از صفحه خونده یا ذخیره نمی‌شه و هیچ داده‌ای از گوشیت خارج نمی‌شه.\n\n" +
                    "توی صفحه بعد «مکث» رو روشن کن."
            )
            .setNegativeButton("بعداً", null)
            .setPositiveButton("متوجه شدم، بریم") { _, _ -> Permissions.openOverlay(requireContext()) }
            .show()
    }
}
