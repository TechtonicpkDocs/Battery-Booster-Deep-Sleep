package pk.techtonic.batterybooster

import android.content.Context

object Prefs {
    private const val NAME = "battery_booster"

    // User ka hukm (2026-12-14): default sirf kirizuku + khud app mehfooz.
    // Baqi sab (Termux, Tailscale, WhatsApp, Muse) kill hon gay.
    val DEFAULT_WHITELIST = setOf(
        "moe.shizuku.privileged.api",
        "pk.techtonic.batterybooster",
        "pk.techtonic.batterybooster.debug"
    )

    private fun sp(ctx: Context) = ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun isEnabled(ctx: Context): Boolean = sp(ctx).getBoolean("enabled", false)
    fun setEnabled(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("enabled", v).apply()

    fun intervalSec(ctx: Context): Int = sp(ctx).getInt("interval", 30)
    fun setIntervalSec(ctx: Context, v: Int) = sp(ctx).edit().putInt("interval", v).apply()

    fun whitelist(ctx: Context): Set<String> {
        val s = sp(ctx)
        if (!s.contains("whitelist")) {
            s.edit().putStringSet("whitelist", DEFAULT_WHITELIST).apply()
            return DEFAULT_WHITELIST
        }
        return s.getStringSet("whitelist", DEFAULT_WHITELIST) ?: DEFAULT_WHITELIST
    }

    fun setWhitelist(ctx: Context, set: Set<String>) {
        // kirizuku + khud app hamesha mehfooz, user unhen hata bhi de to wapas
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
