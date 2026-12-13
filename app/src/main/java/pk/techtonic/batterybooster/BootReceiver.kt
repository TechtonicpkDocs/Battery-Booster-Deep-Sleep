package pk.techtonic.batterybooster

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        // Restart ke baad kirizuku band hota hai, service chalegi lekin
        // Shizuku on hone tak kill nahi hoga — banner/notification bata degi.
        if (Prefs.isEnabled(context)) {
            try { DeepSleepService.start(context) } catch (e: Exception) {}
        }
    }
}
