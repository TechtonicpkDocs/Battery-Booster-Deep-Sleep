package pk.techtonic.batterybooster

import android.content.Context

object Prefs {
    private const val NAME = "battery_booster"

    const val LANG_EN = "en"
    const val LANG_UR = "ur"

    // Always protected by design: kirizuku (the Shizuku provider this app
    // depends on) and this application itself. Everything else is closed
    // unless the user protects it on the Protected Applications screen.
    // v1.2.1 (owner defect 2026-12-27: Deep Sleep on/off not
    // happening): the control chain can never be closed by a
    // sweep, even if the user's stored selection is lost.
    // kirizuku, itself, Termux, Termux:API, Tailscale, Google
    // services and the button app are always protected.
    val DEFAULT_WHITELIST = setOf(
        "moe.shizuku.privileged.api",
        "pk.techtonic.batterybooster",
        "pk.techtonic.batterybooster.debug",
        "com.termux",
        "com.termux.api",
        "com.tailscale.ipn",
        "com.google.android.gms",
        "com.google.android.googlequicksearchbox",
        "pk.techtonic.volumeaudio",
        "pk.techtonic.volumeaudio.debug"
    )

    private fun sp(ctx: Context) = ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun language(ctx: Context): String =
        sp(ctx).getString("language", LANG_EN) ?: LANG_EN

    fun setLanguage(ctx: Context, lang: String) =
        sp(ctx).edit().putString("language", lang).apply()

    fun isEnabled(ctx: Context): Boolean = sp(ctx).getBoolean("enabled", false)
    // commit(), not apply(): the button app reads this exact
    // file back to verify, so the value must be on disk before
    // the toggle returns. apply() could be lost if the cached
    // process was killed before the async flush.
    fun setEnabled(ctx: Context, v: Boolean): Boolean =
        sp(ctx).edit().putBoolean("enabled", v).commit()

    fun intervalSec(ctx: Context): Int = sp(ctx).getInt("interval", 30)
    fun setIntervalSec(ctx: Context, v: Int) = sp(ctx).edit().putInt("interval", v).apply()

    /**
     * The protected set, read fresh from storage on every call so a sweep
     * always honours the latest selection. kirizuku and this application
     * are unioned in on every read, so they can never be unprotected.
     */
    fun whitelist(ctx: Context): Set<String> {
        val s = sp(ctx)
        if (!s.contains("whitelist")) {
            s.edit().putStringSet("whitelist", DEFAULT_WHITELIST).apply()
            return DEFAULT_WHITELIST
        }
        val stored = s.getStringSet("whitelist", DEFAULT_WHITELIST) ?: DEFAULT_WHITELIST
        return stored + DEFAULT_WHITELIST
    }

    /**
     * How many protected applications are actually installed. The stored set
     * holds both the release and debug package names of this application,
     * so a raw size would over-count by one.
     */
    fun protectedInstalledCount(ctx: Context): Int =
        whitelist(ctx).count { pkg ->
            try {
                ctx.packageManager.getApplicationInfo(pkg, 0)
                true
            } catch (e: Exception) {
                pkg == "moe.shizuku.privileged.api"
            }
        }

    fun setWhitelist(ctx: Context, set: Set<String>) {
        val safe = set.toMutableSet()
        safe.addAll(DEFAULT_WHITELIST)
        sp(ctx).edit().putStringSet("whitelist", safe).apply()
    }

    fun killCount(ctx: Context): Long = sp(ctx).getLong("kill_count", 0)
    fun addKills(ctx: Context, n: Int) {
        if (n <= 0) return
        sp(ctx).edit().putLong("kill_count", killCount(ctx) + n).apply()
    }

    fun log(ctx: Context): String = sp(ctx).getString("log", "") ?: ""
    fun addLog(ctx: Context, line: String) {
        val old = log(ctx).lines().filter { it.isNotBlank() }
        val kept = (listOf(line) + old).take(30)
        sp(ctx).edit().putString("log", kept.joinToString("\n")).apply()
    }
    fun clearLog(ctx: Context) = sp(ctx).edit().putString("log", "").putLong("kill_count", 0).apply()
}
