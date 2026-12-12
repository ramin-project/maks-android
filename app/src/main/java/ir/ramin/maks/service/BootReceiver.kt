package ir.ramin.maks.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import ir.ramin.maks.data.Prefs
import ir.ramin.maks.util.Permissions

/** Restarts the monitor after a reboot when it was enabled and both permissions are still granted. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        if (Prefs(context).monitoringEnabled && Permissions.monitorReady(context)) {
            MaksMonitorService.start(context)
        }
    }
}
