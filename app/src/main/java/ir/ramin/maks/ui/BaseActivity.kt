package ir.ramin.maks.ui

import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

/** Forces Persian (RTL) for every screen and dialog, whatever the phone language is. */
open class BaseActivity : AppCompatActivity() {
    override fun attachBaseContext(newBase: Context) {
        val fa = Locale("fa")
        val cfg = Configuration(newBase.resources.configuration)
        cfg.setLocale(fa)
        cfg.setLayoutDirection(fa)
        super.attachBaseContext(newBase.createConfigurationContext(cfg))
    }
}
