package pk.techtonic.batterybooster

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Deep Sleep on/off by physical button (his order 2026-12-16):
 * Volume Player Volume Up 6 taps bhejta hai, yeh receiver toggle
 * karta hai aur KHUD asal result awaz mein bolta hai. Protected by
 * signature permission, sirf fleet apps (same signer) bhej sakti hain.
 */
class ToggleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION) return
        val ctx = context.applicationContext
        val target = !Prefs.isEnabled(ctx)
        Prefs.setEnabled(ctx, target)
        try {
            if (target) DeepSleepService.start(ctx) else DeepSleepService.stop(ctx)
        } catch (e: Exception) {}
        val msg = if (target)
            "Deep Sleep on hai. Selected apps ke ilawa sab band honge"
        else
            "Deep Sleep off hai. Ab koi bhi app Agent se chal sakti hai"
        val pending = goAsync()
        var tts: TextToSpeech? = null
        tts = TextToSpeech(ctx) { status ->
            if (status == TextToSpeech.SUCCESS) {
                try {
                    tts?.language = Locale("ur", "PK")
                    tts?.speak(msg, TextToSpeech.QUEUE_FLUSH, null, "deepsleep")
                } catch (e: Exception) {}
            }
            Handler(Looper.getMainLooper()).postDelayed({
                try { tts?.shutdown() } catch (e: Exception) {}
                try { pending.finish() } catch (e: Exception) {}
            }, 6000)
        }
    }

    companion object {
        const val ACTION = "pk.techtonic.batterybooster.TOGGLE_DEEP_SLEEP"
    }
}
