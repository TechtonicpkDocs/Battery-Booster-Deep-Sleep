package pk.techtonic.batterybooster

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat

class DeepSleepService : Service() {

    @Volatile private var running = false
    private var thread: Thread? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(NOTIF_ID, buildNotification("Deep Sleep ON hai / جاری ہے"))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!running) {
            running = true
            thread = Thread { loop() }.apply { isDaemon = true; start() }
        }
        return START_STICKY
    }

    private fun loop() {
        while (running && Prefs.isEnabled(this)) {
            // Wakelock sirf sweep ke doran, phir chhor do — khud battery na khaye.
            // Screen off par CPU so jaye to sweep der se hoga, yeh battery ke
            // liye acha hai; jagte hi sweep ho jata hai.
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            val wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "BatteryBooster:sweep")
            try {
                wl.acquire(60_000)
                val r = Killer.sweep(this)
                val msg = when {
                    r.error != null -> "Shizuku band hai — kill ruk gaya / شیزوکو بند ہے"
                    r.killed.isNotEmpty() -> "Band ki gayin: " + r.killed.size +
                        " apps (kul " + Prefs.killCount(this) + ")"
                    else -> "Deep Sleep ON hai / جاری ہے"
                }
                val nm = getSystemService(NotificationManager::class.java)
                nm?.notify(NOTIF_ID, buildNotification(msg))
            } catch (e: Exception) {
                // agla cycle phir koshish karega
            } finally {
                try { if (wl.isHeld) wl.release() } catch (e: Exception) {}
            }
            val waitMs = Prefs.intervalSec(this) * 1000L
            var slept = 0L
            while (running && Prefs.isEnabled(this) && slept < waitMs) {
                try { Thread.sleep(1000) } catch (e: InterruptedException) { break }
                slept += 1000
            }
        }
        running = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        running = false
        thread?.interrupt()
        super.onDestroy()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL, "Deep Sleep", NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(ch)
        }
    }

    private fun buildNotification(text: String): Notification {
        val pi = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setContentTitle("Battery Booster Deep Sleep")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val CHANNEL = "deep_sleep"
        private const val NOTIF_ID = 42

        fun start(ctx: Context) {
            val i = Intent(ctx, DeepSleepService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ctx.startForegroundService(i)
            else ctx.startService(i)
        }

        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, DeepSleepService::class.java))
        }
    }
}
