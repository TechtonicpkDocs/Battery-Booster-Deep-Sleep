package pk.techtonic.batterybooster

import android.content.Context
import android.content.pm.ApplicationInfo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Killer {

    data class Result(val killed: List<String>, val error: String?)

    /** Installed user applications. System applications are never closed. */
    fun userPackages(ctx: Context): Set<String> {
        val pm = ctx.packageManager
        val out = HashSet<String>()
        for (app in pm.getInstalledApplications(0)) {
            val isSystem = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                (app.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            if (!isSystem) out.add(app.packageName)
        }
        return out
    }

    fun appLabel(ctx: Context, pkg: String): String {
        return try {
            val pm = ctx.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
        } catch (e: Exception) {
            if (pkg == "moe.shizuku.privileged.api") "kirizuku (Shizuku)" else pkg
        }
    }

    /**
     * One sweep: look at the running processes and force-stop every user
     * application that is not protected, not a system application, not this
     * application and not the application currently on screen. The shell
     * runs through Shizuku. The protected set is read fresh from Prefs on
     * every sweep, so the latest selection is always honoured. [ctx] must
     * be locale-wrapped so error messages follow the selected language.
     */
    fun sweep(ctx: Context): Result {
        if (!ShizukuRunner.isReady()) {
            return Result(emptyList(), ctx.getString(R.string.err_shizuku_off))
        }
        // Running process names + foreground application, one shell call.
        val probe = ShizukuRunner.runShell(
            "ps -A -o NAME 2>/dev/null; echo __FOCUS__; " +
            "dumpsys window windows 2>/dev/null | grep -m1 mCurrentFocus"
        )
        if (probe.code != 0 && probe.stdout.isBlank()) {
            return Result(
                emptyList(),
                ctx.getString(R.string.err_shell, probe.stderr.take(120))
            )
        }
        val parts = probe.stdout.split("__FOCUS__")
        val running = HashSet<String>()
        for (line in parts[0].lines()) {
            val name = line.trim().substringBefore(":")
            if (name.contains(".")) running.add(name)
        }
        var foreground: String? = null
        if (parts.size > 1) {
            val m = Regex("""([a-zA-Z][a-zA-Z0-9_]*(?:\.[a-zA-Z][a-zA-Z0-9_]*)+)/""")
                .find(parts[1])
            foreground = m?.groupValues?.get(1)
        }

        val whitelist = Prefs.whitelist(ctx)
        val users = userPackages(ctx)
        val targets = running.filter { pkg ->
            pkg in users &&
            pkg !in whitelist &&
            pkg != ctx.packageName &&
            pkg != foreground
        }.sorted()

        if (targets.isEmpty()) return Result(emptyList(), null)

        val script = targets.joinToString("; ") { "am force-stop $it" } + "; echo __DONE__"
        val res = ShizukuRunner.runShell(script)
        if (!res.stdout.contains("__DONE__")) {
            return Result(
                emptyList(),
                ctx.getString(R.string.err_force_stop, res.stderr.take(120))
            )
        }
        val time = SimpleDateFormat("HH:mm", Locale.US).format(Date())
        for (pkg in targets) {
            Prefs.addLog(ctx, "$time  " + appLabel(ctx, pkg) + "  ($pkg)")
        }
        Prefs.addKills(ctx, targets.size)
        return Result(targets, null)
    }
}
