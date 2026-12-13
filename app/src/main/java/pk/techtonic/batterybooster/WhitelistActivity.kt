package pk.techtonic.batterybooster

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class WhitelistActivity : AppCompatActivity() {

    data class Row(val pkg: String, val label: String)

    private var allRows: List<Row> = emptyList()
    private var shown: List<Row> = emptyList()
    private lateinit var list: ListView
    private lateinit var tvCount: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_whitelist)
        list = findViewById(R.id.listApps)
        tvCount = findViewById(R.id.tvWlCount)

        Thread {
            val rows = Killer.userPackages(this)
                .map { Row(it, Killer.appLabel(this, it)) }
                .sortedWith(compareBy(
                    { it.pkg !in Prefs.whitelist(this) },
                    { it.label.lowercase() }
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

    private fun show(rows: List<Row>) {
        shown = rows
        updateCount()
        list.adapter = object : ArrayAdapter<Row>(this, 0, rows) {
            override fun getView(pos: Int, convertView: View?, parent: ViewGroup): View {
                val row = rows[pos]
                val box = LinearLayout(this@WhitelistActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    setPadding(24, 16, 24, 16)
                }
                val texts = LinearLayout(this@WhitelistActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                }
                texts.addView(TextView(this@WhitelistActivity).apply {
                    text = row.label
                    textSize = 17f
                    setTextColor(0xFFFFFFFF.toInt())
                })
                texts.addView(TextView(this@WhitelistActivity).apply {
                    text = row.pkg
                    textSize = 13f
                    setTextColor(0xFFA0AEC0.toInt())
                })
                box.addView(texts)
                val locked = row.pkg in Prefs.DEFAULT_WHITELIST
                val cb = CheckBox(this@WhitelistActivity).apply {
                    isChecked = row.pkg in Prefs.whitelist(this@WhitelistActivity)
                    isEnabled = !locked
                    minWidth = 120
                    minHeight = 120
                }
                cb.setOnCheckedChangeListener { _, checked ->
                    val set = Prefs.whitelist(this@WhitelistActivity).toMutableSet()
                    if (checked) set.add(row.pkg) else set.remove(row.pkg)
                    Prefs.setWhitelist(this@WhitelistActivity, set)
                    updateCount()
                }
                box.addView(cb)
                box.setOnClickListener { if (!locked) cb.isChecked = !cb.isChecked }
                return box
            }
        }
    }

    private fun updateCount() {
        tvCount.text = "Mehfooz apps: " + Prefs.whitelist(this).size +
            "  |  Kul apps: " + allRows.size
    }
}
