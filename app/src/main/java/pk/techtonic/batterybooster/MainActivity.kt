package pk.techtonic.batterybooster

import android.Manifest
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

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var banner: View
    private lateinit var switchMain: Switch
    private lateinit var tvCount: TextView
    private lateinit var tvLog: TextView
    private val handler = Handler(Looper.getMainLooper())
    private var refreshing = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        tvStatus = findViewById(R.id.tvStatus)
        banner = findViewById(R.id.bannerShizuku)
        switchMain = findViewById(R.id.switchMain)
        tvCount = findViewById(R.id.tvCount)
        tvLog = findViewById(R.id.tvLog)

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 7)
        }

        switchMain.isChecked = Prefs.isEnabled(this)
        switchMain.setOnCheckedChangeListener { _, on ->
            Prefs.setEnabled(this, on)
            if (on) {
                DeepSleepService.start(this)
                toast("Deep Sleep ON — kirizuku ke siwa sab band hongi")
            } else {
                DeepSleepService.stop(this)
                toast("Deep Sleep OFF")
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
            toast("Band kar raha hoon...")
            Thread {
                val r = Killer.sweep(this)
                runOnUiThread {
                    when {
                        r.error != null -> toast(r.error)
                        r.killed.isEmpty() -> toast("Koi app band karne wali nahi mili")
                        else -> toast(r.killed.size.toString() + " apps band kar di gayin")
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
                tvStatus.text = "DEEP SLEEP ON\nڈیپ سلیپ جاری ہے"
                tvStatus.setBackgroundResource(R.drawable.circle_on)
                tvStatus.setTextColor(0xFF00F2FE.toInt())
            }
            on && !ready -> {
                tvStatus.text = "ON hai lekin\nShizuku band hai"
                tvStatus.setBackgroundResource(R.drawable.circle_warn)
                tvStatus.setTextColor(0xFFFFB703.toInt())
            }
            else -> {
                tvStatus.text = "DEEP SLEEP OFF\nڈیپ سلیپ بند ہے"
                tvStatus.setBackgroundResource(R.drawable.circle_off)
                tvStatus.setTextColor(0xFFA0AEC0.toInt())
            }
        }
        tvCount.text = "Band ki gayi apps: " + Prefs.killCount(this)
        val log = Prefs.log(this)
        tvLog.text = if (log.isBlank()) "Abhi kuch band nahi hua." else log
    }

    private fun toast(msg: String) =
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
}
