package digital.quebracho.lapacho

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/** The two switches in the app: on their own, whatever the phone's touch sounds say. */
data class FeedbackPrefs(val vibrate: Boolean = true, val sound: Boolean = false) {
    /** A key makes no noise on a phone that was told to be quiet. */
    fun sounds(ringerMode: Int): Boolean = sound && ringerMode == AudioManager.RINGER_MODE_NORMAL

    companion object {
        const val VIBRATE_KEY = "key_vibration"
        const val SOUND_KEY = "key_sound"

        /**
         * Whether the phone silences the key sound now. With Do Not Disturb
         * on, Android tells apps the ringer is silent though the user sees it
         * on normal; and the system volume, which the sound plays at, can be
         * at 0 on its own on some phones.
         */
        fun silenced(ringerMode: Int, systemVolume: Int, muted: Boolean): Boolean =
            ringerMode != AudioManager.RINGER_MODE_NORMAL || muted || systemVolume == 0

        fun read(get: (String) -> String?) = FeedbackPrefs().let {
            FeedbackPrefs(get(VIBRATE_KEY)?.toBooleanStrictOrNull() ?: it.vibrate, get(SOUND_KEY)?.toBooleanStrictOrNull() ?: it.sound)
        }
    }
}

/** The phone's side of [KeyFeedback]: each of these calls a system service and may wait for it. */
interface KeyOutput {
    /** Gets the sound ready to play at once. */
    fun load()
    fun ringerMode(): Int
    fun click()
    fun buzz()
    fun rejected()
}

/**
 * What a key press feels and sounds like. One sound for every key, in every
 * field: a different one per key would say out loud what is being typed.
 *
 * Every call to the [phone] runs on a thread of its own: it can take longer
 * than the time between two keys, and the letter must not wait for it.
 */
class KeyFeedback(private val phone: KeyOutput) {
    // One thread, gone after a while without keys.
    private val worker = ThreadPoolExecutor(0, 1, 10, TimeUnit.SECONDS, LinkedBlockingQueue())
    private val unfinished = AtomicInteger()

    @Volatile var prefs = FeedbackPrefs()
        set(value) {
            field = value
            if (value.sound) run(phone::load)
        }

    /** Skipped while an earlier one is still going: a late buzz is worse than none. */
    fun press() {
        if (unfinished.get() == 0) play(prefs)
    }

    /** What a key would do with [prefs], whatever else is going on. */
    fun sample(prefs: FeedbackPrefs) {
        this.prefs = prefs
        play(prefs)
    }

    private fun play(now: FeedbackPrefs) {
        if (!now.vibrate && !now.sound) return
        run {
            if (now.vibrate) phone.buzz()
            if (now.sound && now.sounds(phone.ringerMode())) phone.click()
        }
    }

    fun buzz() {
        if (prefs.vibrate) run(phone::buzz)
    }

    /** Two ticks: that tap typed nothing, tap again. */
    fun rejected() {
        if (prefs.vibrate) run(phone::rejected)
    }

    private fun run(ask: () -> Unit) {
        unfinished.incrementAndGet()
        worker.execute { try { ask() } finally { unfinished.decrementAndGet() } }
    }
}

class PhoneOutput(context: Context) : KeyOutput {
    private val vibrator = context.getSystemService(Vibrator::class.java)
    private val audio = context.getSystemService(AudioManager::class.java)

    // Android asks for this before the first one. With the phone's touch sounds
    // off nobody else does, and then it opens the file on every key.
    override fun load() = audio.loadSoundEffects()

    override fun ringerMode() = audio.ringerMode

    // With a volume of its own, Android skips the system's touch sounds switch.
    override fun click() = audio.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD, VOLUME)

    override fun buzz() = vibrate(VibrationEffect.createOneShot(PRESS_MS, VibrationEffect.DEFAULT_AMPLITUDE))

    override fun rejected() = vibrate(VibrationEffect.createWaveform(longArrayOf(0, 25, 70, 25), -1))

    private fun vibrate(effect: VibrationEffect) {
        // Said out loud: left to guess, Android took one of the two for something else.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH))
        } else {
            vibrator.vibrate(effect)
        }
    }

    private companion object {
        const val PRESS_MS = 15L
        const val VOLUME = 0.5f
    }
}
