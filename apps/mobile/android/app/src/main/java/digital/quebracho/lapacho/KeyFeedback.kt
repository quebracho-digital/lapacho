package digital.quebracho.lapacho

import android.content.Context
import android.media.AudioManager
import android.os.VibrationEffect
import android.os.Vibrator

/** The two switches in the app: on their own, whatever the phone's touch sounds say. */
data class FeedbackPrefs(val vibrate: Boolean = true, val sound: Boolean = false) {
    /** A key makes no noise on a phone that was told to be quiet. */
    fun sounds(ringerMode: Int): Boolean = sound && ringerMode == AudioManager.RINGER_MODE_NORMAL

    companion object {
        const val VIBRATE_KEY = "key_vibration"
        const val SOUND_KEY = "key_sound"

        fun read(get: (String) -> String?) = FeedbackPrefs().let {
            FeedbackPrefs(get(VIBRATE_KEY)?.toBooleanStrictOrNull() ?: it.vibrate, get(SOUND_KEY)?.toBooleanStrictOrNull() ?: it.sound)
        }
    }
}

/**
 * What a key press feels and sounds like. One sound for every key, in every
 * field: a different one per key would say out loud what is being typed.
 */
class KeyFeedback(context: Context) {
    var prefs = FeedbackPrefs()
    private val vibrator = context.getSystemService(Vibrator::class.java)
    private val audio = context.getSystemService(AudioManager::class.java)

    fun press() {
        buzz()
        // With a volume of its own, Android skips the system's touch sounds switch.
        if (prefs.sounds(audio.ringerMode)) audio.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD, VOLUME)
    }

    fun buzz() = vibrate(VibrationEffect.createOneShot(PRESS_MS, VibrationEffect.DEFAULT_AMPLITUDE))

    private fun vibrate(effect: VibrationEffect) {
        if (prefs.vibrate) vibrator.vibrate(effect)
    }

    private companion object {
        const val PRESS_MS = 15L
        const val VOLUME = 0.5f
    }
}
