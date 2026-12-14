package pk.techtonic.batterybooster

import android.content.Context
import android.content.res.Configuration
import android.graphics.Typeface
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.util.Locale

/**
 * Language system: professional English by default, professional Urdu
 * (Nastaleeq, RTL) when the user switches. The choice is stored in Prefs
 * and survives restarts and application updates.
 */
object LocaleHelper {

    fun isUrdu(ctx: Context): Boolean = Prefs.language(ctx) == Prefs.LANG_UR

    /** Wrap a base context with the stored locale (attachBaseContext). */
    fun wrap(base: Context): Context {
        val lang = Prefs.language(base)
        val locale = Locale(lang)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }

    @Volatile
    private var nastaleeq: Typeface? = null

    fun nastaleeqTypeface(ctx: Context): Typeface {
        nastaleeq?.let { return it }
        val tf = try {
            Typeface.createFromAsset(ctx.assets, "fonts/jameel_noori_nastaleeq.ttf")
        } catch (e: Exception) {
            Typeface.DEFAULT
        }
        nastaleeq = tf
        return tf
    }

    /**
     * In Urdu mode, apply the embedded Jameel Noori Nastaleeq typeface to
     * every TextView in the tree, scale text up so Nastaleeq stays legible,
     * and open the line spacing to 1.3 so stacked glyphs are not clipped.
     * Font padding stays enabled for the same reason.
     */
    fun applyUrduTypography(root: View) {
        if (!isUrdu(root.context)) return
        val tf = nastaleeqTypeface(root.context)
        applyRecursive(root, tf)
    }

    private fun applyRecursive(view: View, tf: Typeface) {
        if (view is TextView) {
            view.typeface = tf
            view.setLineSpacing(0f, 1.3f)
            view.includeFontPadding = true
            val px = view.textSize
            view.setTextSize(TypedValue.COMPLEX_UNIT_PX, px * 1.25f)
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) applyRecursive(view.getChildAt(i), tf)
        }
    }

    /**
     * Wire the English | Urdu switcher present at the top of each screen.
     * The active language is highlighted; choosing the other stores it in
     * Prefs and recreates the screen in that language.
     */
    fun bindLanguageToggle(activity: AppCompatActivity) {
        val en = activity.findViewById<Button>(R.id.btnLangEn) ?: return
        val ur = activity.findViewById<Button>(R.id.btnLangUr) ?: return
        val urdu = isUrdu(activity)
        styleToggleButton(en, !urdu)
        styleToggleButton(ur, urdu)
        en.setOnClickListener { if (urdu) switchTo(activity, Prefs.LANG_EN) }
        ur.setOnClickListener { if (!urdu) switchTo(activity, Prefs.LANG_UR) }
    }

    private fun styleToggleButton(btn: Button, active: Boolean) {
        if (active) {
            btn.setBackgroundResource(R.drawable.btn_teal)
            btn.setTextColor(ContextCompat.getColor(btn.context, R.color.navy))
        } else {
            btn.setBackgroundResource(R.drawable.btn_outline)
            btn.setTextColor(ContextCompat.getColor(btn.context, R.color.teal))
        }
    }

    private fun switchTo(activity: AppCompatActivity, lang: String) {
        Prefs.setLanguage(activity, lang)
        activity.recreate()
    }

    /** Style one programmatically created TextView for Urdu mode. */
    fun styleTextView(tv: TextView) {
        if (!isUrdu(tv.context)) return
        tv.typeface = nastaleeqTypeface(tv.context)
        tv.setLineSpacing(0f, 1.3f)
        tv.includeFontPadding = true
        tv.setTextSize(TypedValue.COMPLEX_UNIT_PX, tv.textSize * 1.25f)
    }
}
