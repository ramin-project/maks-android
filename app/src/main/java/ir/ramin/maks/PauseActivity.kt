package ir.ramin.maks

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import com.google.android.material.button.MaterialButton
import ir.ramin.maks.core.DayKey
import ir.ramin.maks.core.MessagePicker
import ir.ramin.maks.core.Messages
import ir.ramin.maks.core.PersianFormat
import ir.ramin.maks.data.AppCatalog
import ir.ramin.maks.data.Prefs
import ir.ramin.maks.data.UsageRepository
import ir.ramin.maks.ui.BaseActivity
import ir.ramin.maks.ui.CountdownView
import ir.ramin.maks.util.Permissions
import java.util.concurrent.Executors

/** Full-screen mindful pause shown on top of a protected app. Back never lets you in. */
class PauseActivity : BaseActivity() {

    private lateinit var prefs: Prefs
    private lateinit var ivIcon: ImageView
    private lateinit var tvAppName: TextView
    private lateinit var tvTitle: TextView
    private lateinit var tvUsage: TextView
    private lateinit var tvMessage: TextView
    private lateinit var tvResisted: TextView
    private lateinit var countdown: CountdownView
    private lateinit var btnHome: MaterialButton
    private lateinit var btnEnter: MaterialButton

    private val handler = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()

    private var pkg = ""
    private var appName = ""
    private var reason = REASON_OPEN
    private var totalMs = 15_000L
    private var remainingMs = 15_000L
    private var lastTick = 0L
    private var ticking = false
    private var stoppedSinceShown = false

    private val tick = object : Runnable {
        override fun run() {
            val now = SystemClock.elapsedRealtime()
            remainingMs -= now - lastTick
            lastTick = now
            if (remainingMs <= 0L) {
                remainingMs = 0L
                ticking = false
                render()
                return
            }
            render()
            handler.postDelayed(this, 50L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pause)
        prefs = Prefs(this)
        ivIcon = findViewById(R.id.iv_app_icon)
        tvAppName = findViewById(R.id.tv_app_name)
        tvTitle = findViewById(R.id.tv_title)
        tvUsage = findViewById(R.id.tv_usage)
        tvMessage = findViewById(R.id.tv_message)
        tvResisted = findViewById(R.id.tv_resisted)
        countdown = findViewById(R.id.countdown)
        btnHome = findViewById(R.id.btn_home)
        btnEnter = findViewById(R.id.btn_enter)

        btnHome.setOnClickListener { resist() }
        btnEnter.setOnClickListener { enter() }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = resist()
        })
        bind(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val newPkg = intent.getStringExtra(EXTRA_PACKAGE).orEmpty()
        val newReason = intent.getStringExtra(EXTRA_REASON) ?: REASON_OPEN
        if (newPkg != pkg || newReason != reason || stoppedSinceShown) {
            setIntent(intent)
            bind(intent)
        }
    }

    private fun bind(i: Intent) {
        pkg = i.getStringExtra(EXTRA_PACKAGE).orEmpty()
        appName = i.getStringExtra(EXTRA_APP_NAME) ?: AppCatalog.label(this, pkg)
        reason = i.getStringExtra(EXTRA_REASON) ?: REASON_OPEN
        stoppedSinceShown = false
        MaksRuntime.pausePackage = pkg

        stopTicking()
        totalMs = prefs.pauseSeconds.coerceAtLeast(1) * 1000L
        remainingMs = totalMs

        ivIcon.setImageDrawable(AppCatalog.icon(this, pkg) ?: ContextCompat.getDrawable(this, R.mipmap.ic_launcher))
        tvAppName.text = appName
        tvTitle.text = when (reason) {
            REASON_SESSION_END -> "زمان مجازت تموم شد"
            else -> "یه لحظه مکث کن"
        }
        tvMessage.text = if (reason == REASON_SESSION_END) Messages.SESSION_END else pickMessage()
        tvResisted.text = "مقاومت موفق امروز: " + PersianFormat.num(prefs.resistedOn(DayKey.of(System.currentTimeMillis())))
        loadUsage()
        render()
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) startTicking()
    }

    private fun pickMessage(): String {
        val all = Messages.DEFAULTS + prefs.customMessages
        val r = MessagePicker.next(all.size, prefs.messageBag, prefs.lastMessageIndex)
        prefs.messageBag = r.bag
        prefs.lastMessageIndex = r.index
        return Messages.render(all[r.index], prefs.pauseSeconds)
    }

    private fun loadUsage() {
        tvUsage.visibility = View.GONE
        if (!Permissions.hasUsageAccess(this)) return
        val app = applicationContext
        val p = pkg
        val name = appName
        io.execute {
            val ms = UsageRepository(app).today()[p] ?: 0L
            runOnUiThread {
                if (isFinishing || isDestroyed || p != pkg) return@runOnUiThread
                tvUsage.text = if (ms < 60_000L) {
                    "امروز هنوز وقتت رو اینجا نگذروندی"
                } else {
                    "امروز تا الان: " + PersianFormat.duration(ms) + " توی " + name + " بودی"
                }
                tvUsage.visibility = View.VISIBLE
            }
        }
    }

    private fun render() {
        val secs = PersianFormat.secondsLeft(remainingMs)
        countdown.setProgress(if (totalMs > 0) remainingMs.toFloat() / totalMs else 0f, PersianFormat.num(secs))
        if (remainingMs > 0L) {
            btnEnter.isEnabled = false
            btnEnter.text = "ادامه به " + appName + " (" + PersianFormat.num(secs) + " ثانیه)"
        } else {
            btnEnter.isEnabled = true
            btnEnter.text = "ورود به " + appName
        }
    }

    private fun startTicking() {
        if (ticking || remainingMs <= 0L) return
        ticking = true
        lastTick = SystemClock.elapsedRealtime()
        handler.post(tick)
    }

    private fun stopTicking() {
        ticking = false
        handler.removeCallbacks(tick)
    }

    private fun resist() {
        prefs.incResisted()
        goHome()
        finish()
    }

    private fun enter() {
        if (remainingMs > 0L) return
        MaksRuntime.onEnter(pkg, prefs.sessionMinutes)
        prefs.incEntered()
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    private fun goHome() {
        val home = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            startActivity(home)
        } catch (e: Exception) {
            // no launcher? just close
        }
    }

    override fun onStart() {
        super.onStart()
        MaksRuntime.pauseVisible = true
        MaksRuntime.pausePackage = pkg
        MaksRuntime.clearPauseRequest()
    }

    override fun onResume() {
        super.onResume()
        startTicking()
    }

    override fun onPause() {
        stopTicking()
        super.onPause()
    }

    override fun onStop() {
        MaksRuntime.pauseVisible = false
        stoppedSinceShown = true
        super.onStop()
    }

    /** Home / Recents pressed: dismiss the pause; the app underneath stays locked. */
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!isFinishing) finish()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        io.shutdownNow()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_PACKAGE = "target_package"
        const val EXTRA_APP_NAME = "target_app_name"
        const val EXTRA_REASON = "reason"
        const val REASON_OPEN = "open"
        const val REASON_SESSION_END = "session_end"
    }
}
