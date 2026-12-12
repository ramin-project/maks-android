package ir.ramin.maks.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.PowerManager
import android.view.inputmethod.InputMethodManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import ir.ramin.maks.MainActivity
import ir.ramin.maks.MaksRuntime
import ir.ramin.maks.PauseActivity
import ir.ramin.maks.R
import ir.ramin.maks.core.ForegroundTracker
import ir.ramin.maks.core.PauseReason
import ir.ramin.maks.core.PauseRequest
import ir.ramin.maks.core.UsageCalculator
import ir.ramin.maks.core.UsageEventLite
import ir.ramin.maks.data.AppCatalog
import ir.ramin.maks.data.Prefs
import ir.ramin.maks.util.Permissions

/**
 * Foreground service that watches which app is on screen using UsageStatsManager.
 * Polls every 600 ms while the screen is on and does nothing while it is off.
 */
class MaksMonitorService : Service() {

    private lateinit var prefs: Prefs
    private lateinit var usm: UsageStatsManager
    private lateinit var thread: HandlerThread
    private lateinit var handler: Handler
    private lateinit var tracker: ForegroundTracker

    @Volatile private var protectedSet: Set<String> = emptySet()
    @Volatile private var ignored: Set<String> = emptySet()
    private var lastEventTime = 0L
    private var polling = false
    private var receiverRegistered = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> handler.post { stopPolling(); tracker.onScreenOff(System.currentTimeMillis()) }
                Intent.ACTION_SCREEN_ON -> handler.post { startPolling() }
            }
        }
    }

    private val pollTask = object : Runnable {
        override fun run() {
            if (!polling) return
            try {
                poll()
            } catch (e: Exception) {
                // never crash the monitor
            }
            if (polling) handler.postDelayed(this, POLL_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        thread = HandlerThread("maks-monitor").also { it.start() }
        handler = Handler(thread.looper)
        tracker = ForegroundTracker(
            MaksRuntime.unlocks,
            isProtected = { it in protectedSet },
            isIgnored = { it in ignored }
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startInForeground()
        if (!Permissions.monitorReady(this) || !prefs.monitoringEnabled) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!receiverRegistered) {
            val f = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
            }
            ContextCompat.registerReceiver(this, screenReceiver, f, ContextCompat.RECEIVER_NOT_EXPORTED)
            receiverRegistered = true
        }
        handler.post {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            if (pm.isInteractive) startPolling() else stopPolling()
        }
        return START_STICKY
    }

    private fun startInForeground() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.notif_channel), NotificationManager.IMPORTANCE_LOW).apply {
                setShowBadge(false)
            }
        )
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n: Notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.notif_title))
            .setContentText(getString(R.string.notif_text))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(open)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, n)
        }
    }

    private fun startPolling() {
        if (polling) return
        refreshIgnored()
        protectedSet = prefs.protectedPackages
        lastEventTime = System.currentTimeMillis() - 10_000L
        polling = true
        handler.post(pollTask)
    }

    private fun stopPolling() {
        polling = false
        handler.removeCallbacks(pollTask)
    }

    /** Own app, system UI and keyboards never count as "the foreground app". */
    private fun refreshIgnored() {
        val set = HashSet<String>()
        set.add(packageName)
        set.add("com.android.systemui")
        set.add("android")
        try {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.enabledInputMethodList.forEach { set.add(it.packageName) }
        } catch (e: Exception) {
            // ignore
        }
        ignored = set
    }

    private fun poll() {
        if (!Permissions.hasOverlay(this) || !Permissions.hasUsageAccess(this)) return
        protectedSet = prefs.protectedPackages
        val now = System.currentTimeMillis()
        val events = ArrayList<UsageEventLite>()
        val q = usm.queryEvents(lastEventTime + 1, now + 1)
        val e = UsageEvents.Event()
        while (q.hasNextEvent()) {
            q.getNextEvent(e)
            if (e.timeStamp > lastEventTime) lastEventTime = e.timeStamp
            if (e.eventType == UsageCalculator.RESUMED) {
                events.add(UsageEventLite(e.timeStamp, e.packageName ?: continue, e.eventType, e.className))
            }
        }
        val showing = { p: String -> MaksRuntime.isPauseShowing(p) }
        val req = tracker.process(events, now, showing) ?: tracker.checkSessionEnd(now, showing)
        if (req != null) launchPause(req)
    }

    private fun launchPause(req: PauseRequest) {
        MaksRuntime.markPauseRequested(req.pkg)
        val intent = Intent(this, PauseActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            )
            putExtra(PauseActivity.EXTRA_PACKAGE, req.pkg)
            putExtra(PauseActivity.EXTRA_APP_NAME, AppCatalog.label(this@MaksMonitorService, req.pkg))
            putExtra(
                PauseActivity.EXTRA_REASON,
                if (req.reason == PauseReason.SESSION_END) PauseActivity.REASON_SESSION_END else PauseActivity.REASON_OPEN
            )
        }
        try {
            startActivity(intent)
        } catch (ex: Exception) {
            MaksRuntime.clearPauseRequest()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        polling = false
        if (receiverRegistered) {
            try { unregisterReceiver(screenReceiver) } catch (e: Exception) { /* ignore */ }
            receiverRegistered = false
        }
        thread.quitSafely()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "maks_monitor"
        private const val NOTIF_ID = 1001
        private const val POLL_MS = 600L

        fun start(ctx: Context) {
            try {
                ContextCompat.startForegroundService(ctx, Intent(ctx, MaksMonitorService::class.java))
            } catch (e: Exception) {
                // background start not allowed right now; will start next time the app is opened
            }
        }

        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, MaksMonitorService::class.java))
        }
    }
}
