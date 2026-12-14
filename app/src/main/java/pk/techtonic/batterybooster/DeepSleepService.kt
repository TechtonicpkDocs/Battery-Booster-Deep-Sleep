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

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(NOTIF_ID, buildNotification(getString(R.string.notif_on)))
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
            // Wake lock only for the duration of the sweep, then released,
            // so the service itself does not drain the battery. With the
            // screen off the CPU may sleep and the sweep simply happens on
            // the next wake, which is good for the battery.
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            val wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "BatteryBooster:sweep")
            try {
                wl.acquire(60_000)
                // Killer.sweep reads the protected set fresh from Prefs on
                // every cycle; nothing is cached in this service.
                val r = Killer.sweep(this)
                val msg = when {
                    r.error != null -> getString(R.string.notif_shizuku_off)
                    r.killed.isNotEmpty() -> getString(
                        R.string.notif_closed, r.killed.size, Prefs.killCount(this)
                    )
                    else -> getString(R.string.notif_on)
                }
                val nm = getSystemService(NotificationManager::class.java)
                nm?.notify(NOTIF_ID, buildNotification(msg))
            } catch (e: Exception) {
                // The next cycle will try again.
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
                CHANNEL, getString(R.string.notif_channel),
                NotificationManager.IMPORTANCE_LOW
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
            .setContentTitle(getString(R.string.notif_title))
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
