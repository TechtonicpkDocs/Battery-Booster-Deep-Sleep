package pk.techtonic.batterybooster

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.RadioGroup
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var banner: View
    private lateinit var switchMain: Switch
    private lateinit var tvCount: TextView
    private lateinit var tvProtectedCount: TextView
    private lateinit var tvLog: TextView
    private val handler = Handler(Looper.getMainLooper())
    private var refreshing = false

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        LocaleHelper.bindLanguageToggle(this)
        LocaleHelper.applyUrduTypography(findViewById(android.R.id.content))
        tvStatus = findViewById(R.id.tvStatus)
        banner = findViewById(R.id.bannerShizuku)
        switchMain = findViewById(R.id.switchMain)
        tvCount = findViewById(R.id.tvCount)
        tvProtectedCount = findViewById(R.id.tvProtectedCount)
        tvLog = findViewById(R.id.tvLog)

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 7)
        }

        switchMain.isChecked = Prefs.isEnabled(this)
        switchMain.setOnCheckedChangeListener { _, on ->
            if (Prefs.isEnabled(this) == on) return@setOnCheckedChangeListener
            Prefs.setEnabled(this, on)
            if (on) {
                DeepSleepService.start(this)
                toast(getString(R.string.toast_on))
            } else {
                DeepSleepService.stop(this)
                toast(getString(R.string.toast_off))
            }
            refresh()
        }

        val rg = findViewById<RadioGroup>(R.id.rgInterval)
        when (Prefs.intervalSec(this)) {
            15 -> rg.check(R.id.rb15)
            60 -> rg.check(R.id.rb60)
            else -> rg.check(R.id.rb30)
        }
        rg.setOnCheckedChangeListener { _, id ->
            val sec = when (id) { R.id.rb15 -> 15; R.id.rb60 -> 60; else -> 30 }
            Prefs.setIntervalSec(this, sec)
        }

        findViewById<Button>(R.id.btnAllow).setOnClickListener {
            ShizukuRunner.requestPermission(100)
            handler.postDelayed({ refresh() }, 1500)
        }

        findViewById<Button>(R.id.btnKillNow).setOnClickListener {
            toast(getString(R.string.toast_closing))
            Thread {
                val r = Killer.sweep(this)
                runOnUiThread {
                    when {
                        r.error != null -> toast(r.error)
                        r.killed.isEmpty() -> toast(getString(R.string.toast_none))
                        else -> toast(getString(R.string.toast_closed, r.killed.size))
                    }
                    refresh()
                }
            }.start()
        }

        findViewById<Button>(R.id.btnWhitelist).setOnClickListener {
            startActivity(Intent(this, WhitelistActivity::class.java))
        }

        findViewById<Button>(R.id.btnClearLog).setOnClickListener {
            Prefs.clearLog(this)
            refresh()
        }
    }

    override fun onResume() {
        super.onResume()
        refreshing = true
        refresh()
        handler.postDelayed(object : Runnable {
            override fun run() {
                if (!refreshing) return
                refresh()
                handler.postDelayed(this, 3000)
            }
        }, 3000)
    }

    override fun onPause() {
        refreshing = false
        handler.removeCallbacksAndMessages(null)
        super.onPause()
    }

    private fun refresh() {
        val ready = ShizukuRunner.isReady()
        banner.visibility = if (ready) View.GONE else View.VISIBLE
        val on = Prefs.isEnabled(this)
        if (switchMain.isChecked != on) switchMain.isChecked = on
        when {
            on && ready -> {
                tvStatus.text = getString(R.string.status_on)
                tvStatus.setBackgroundResource(R.drawable.circle_on)
                tvStatus.setTextColor(ContextCompat.getColor(this, R.color.teal))
            }
            on && !ready -> {
                tvStatus.text = getString(R.string.status_on_no_shizuku)
                tvStatus.setBackgroundResource(R.drawable.circle_warn)
                tvStatus.setTextColor(ContextCompat.getColor(this, R.color.amber))
            }
            else -> {
                tvStatus.text = getString(R.string.status_off)
                tvStatus.setBackgroundResource(R.drawable.circle_off)
                tvStatus.setTextColor(ContextCompat.getColor(this, R.color.muted))
            }
        }
        tvProtectedCount.text =
            getString(R.string.protected_count, Prefs.protectedInstalledCount(this))
        tvCount.text = getString(R.string.closed_count, Prefs.killCount(this))
        val log = Prefs.log(this)
        tvLog.text = if (log.isBlank()) getString(R.string.log_empty) else log
    }

    private fun toast(msg: String) =
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
}
