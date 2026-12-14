package pk.techtonic.batterybooster

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        // After a restart kirizuku is not running yet; the service starts
        // anyway and simply waits, with the banner/notification saying so,
        // until Shizuku is available again.
        if (Prefs.isEnabled(context)) {
            try { DeepSleepService.start(context) } catch (e: Exception) {}
        }
    }
}
