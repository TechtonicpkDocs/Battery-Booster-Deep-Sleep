package pk.techtonic.batterybooster

import android.content.Context
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

/**
 * Protected Applications: every installed user application with its icon,
 * name and package. Checking an application protects it from Deep Sleep;
 * every change is saved immediately and survives restarts and updates.
 * kirizuku and this application are pinned at the top, always checked and
 * locked. System applications are never listed and never closed.
 */
class WhitelistActivity : AppCompatActivity() {

    data class Row(val pkg: String, val label: String, val locked: Boolean)

    private var allRows: List<Row> = emptyList()
    private lateinit var list: ListView
    private lateinit var tvCount: TextView
    private val iconCache = HashMap<String, Drawable?>()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_whitelist)
        LocaleHelper.bindLanguageToggle(this)
        LocaleHelper.applyUrduTypography(findViewById(android.R.id.content))
        list = findViewById(R.id.listApps)
        tvCount = findViewById(R.id.tvWlCount)

        Thread {
            val protected = Prefs.whitelist(this)
            val userPkgs = Killer.userPackages(this).toMutableSet()
            // kirizuku and this application are always shown, pinned first,
            // even if package visibility hides one of them.
            userPkgs.add("moe.shizuku.privileged.api")
            userPkgs.add(packageName)
            val rows = userPkgs
                .map { pkg ->
                    Row(
                        pkg = pkg,
                        label = Killer.appLabel(this, pkg),
                        locked = pkg in Prefs.DEFAULT_WHITELIST
                    )
                }
                .sortedWith(compareBy(
                    { !it.locked },                       // locked rows first
                    { it.pkg !in protected },             // then protected
                    { it.label.lowercase() }              // then alphabetical
                ))
            runOnUiThread {
                allRows = rows
                show(rows)
            }
        }.start()

        findViewById<EditText>(R.id.etSearch).addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val q = (s?.toString() ?: "").trim().lowercase()
                show(if (q.isEmpty()) allRows else allRows.filter {
                    it.label.lowercase().contains(q) || it.pkg.lowercase().contains(q)
                })
            }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })

        findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }
    }

    private fun iconFor(pkg: String): Drawable? {
        if (iconCache.containsKey(pkg)) return iconCache[pkg]
        val icon = try {
            packageManager.getApplicationIcon(pkg)
        } catch (e: Exception) {
            null
        }
        iconCache[pkg] = icon
        return icon
    }

    private fun show(rows: List<Row>) {
        updateCount()
        list.adapter = object : ArrayAdapter<Row>(this, 0, rows) {
            override fun getView(pos: Int, convertView: View?, parent: ViewGroup): View {
                val row = rows[pos]
                val density = resources.displayMetrics.density
                fun dp(v: Int) = (v * density).toInt()

                val box = LinearLayout(this@WhitelistActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(8), dp(10), dp(8), dp(10))
                }

                box.addView(ImageView(this@WhitelistActivity).apply {
                    layoutParams = LinearLayout.LayoutParams(dp(44), dp(44))
                    val icon = iconFor(row.pkg)
                    if (icon != null) setImageDrawable(icon)
                    else setImageResource(android.R.drawable.sym_def_app_icon)
                })

                val texts = LinearLayout(this@WhitelistActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply {
                        marginStart = dp(12)
                        marginEnd = dp(8)
                    }
                }
                texts.addView(TextView(this@WhitelistActivity).apply {
                    text = row.label
                    textSize = 17f
                    setTextColor(ContextCompat.getColor(context, R.color.white))
                    LocaleHelper.styleTextView(this)
                })
                texts.addView(TextView(this@WhitelistActivity).apply {
                    text = if (row.locked) {
                        getString(R.string.always_protected) + "  •  " + row.pkg
                    } else {
                        row.pkg
                    }
                    textSize = 13f
                    setTextColor(
                        ContextCompat.getColor(
                            context,
                            if (row.locked) R.color.teal else R.color.muted
                        )
                    )
                    LocaleHelper.styleTextView(this)
                })
                box.addView(texts)

                val cb = CheckBox(this@WhitelistActivity).apply {
                    isChecked = row.locked ||
                        row.pkg in Prefs.whitelist(this@WhitelistActivity)
                    isEnabled = !row.locked
                    minWidth = dp(56)
                    minHeight = dp(56)
                }
                cb.setOnCheckedChangeListener { _, checked ->
                    val set = Prefs.whitelist(this@WhitelistActivity).toMutableSet()
                    if (checked) set.add(row.pkg) else set.remove(row.pkg)
                    // Saved immediately, on every toggle.
                    Prefs.setWhitelist(this@WhitelistActivity, set)
                    updateCount()
                }
                box.addView(cb)
                box.setOnClickListener { if (!row.locked) cb.isChecked = !cb.isChecked }
                return box
            }
        }
    }

    private fun updateCount() {
        tvCount.text = getString(
            R.string.wl_count,
            Prefs.protectedInstalledCount(this),
            allRows.size
        )
    }
}
