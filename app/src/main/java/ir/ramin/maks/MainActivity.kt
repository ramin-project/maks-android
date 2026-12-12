package ir.ramin.maks

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import ir.ramin.maks.data.AppCatalog
import ir.ramin.maks.data.Prefs
import ir.ramin.maks.util.Permissions
import ir.ramin.maks.ui.AppsFragment
import ir.ramin.maks.ui.BaseActivity
import ir.ramin.maks.ui.SettingsFragment
import ir.ramin.maks.ui.StatsFragment

class MainActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        AppCatalog.ensureDefaults(this)
        val nav = findViewById<BottomNavigationView>(R.id.bottom_nav)
        nav.setOnItemSelectedListener { item ->
            show(item.itemId)
            true
        }
        if (savedInstanceState == null) show(R.id.nav_stats)
        askNotificationsOnce()
    }

    private val notifLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    /** Android 13+: the monitor's quiet notification needs this (the app works even if declined). */
    private fun askNotificationsOnce() {
        val prefs = Prefs(this)
        if (Build.VERSION.SDK_INT >= 33 && !prefs.notifAsked && !Permissions.hasNotifications(this)) {
            prefs.notifAsked = true
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun show(id: Int) {
        val fragment: Fragment = when (id) {
            R.id.nav_apps -> AppsFragment()
            R.id.nav_settings -> SettingsFragment()
            else -> StatsFragment()
        }
        supportFragmentManager.beginTransaction().replace(R.id.container, fragment).commit()
    }
}
