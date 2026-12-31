package digital.quebracho.lapacho

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import digital.quebracho.lapacho.app.R
import java.util.concurrent.CountDownLatch
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/** The switches in the app: on their own, whatever the phone's touch sounds say. [trail] is the keyboard's to draw. */
data class FeedbackPrefs(val vibrate: Boolean = true, val sound: Boolean = false, val trail: Boolean = true) {
    /** A key makes no noise on a phone that was told to be quiet. */
    fun sounds(ringerMode: Int): Boolean = sound && ringerMode == AudioManager.RINGER_MODE_NORMAL

    companion object {
        const val VIBRATE_KEY = "key_vibration"
        const val SOUND_KEY = "key_sound"
        const val TRAIL_KEY = "key_trail"

        /**
         * Whether the phone silences the key sound now. With Do Not Disturb
         * on, Android tells apps the ringer is silent though the user sees it
         * on normal; and the system volume, which the sound plays at, can be
         * at 0 on its own on some phones.
         */
        fun silenced(ringerMode: Int, systemVolume: Int, muted: Boolean): Boolean =
            ringerMode != AudioManager.RINGER_MODE_NORMAL || muted || systemVolume == 0

        fun read(get: (String) -> String?) = FeedbackPrefs().let {
            FeedbackPrefs(
                get(VIBRATE_KEY)?.toBooleanStrictOrNull() ?: it.vibrate,
                get(SOUND_KEY)?.toBooleanStrictOrNull() ?: it.sound,
                get(TRAIL_KEY)?.toBooleanStrictOrNull() ?: it.trail,
            )
        }
    }
}

/** The phone's side of [KeyFeedback]: each of these calls a system service and may wait for it. */
interface KeyOutput {
    /** Gets the sound ready to play at once, or lets go of it. */
    fun load(on: Boolean)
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
            val changed = value.sound != field.sound
            field = value
            if (changed) run { phone.load(value.sound) }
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
            // The sound first: the buzz is the one that can take its time.
            if (now.sound && now.sounds(phone.ringerMode())) phone.click()
            if (now.vibrate) phone.buzz()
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

class PhoneOutput(private val context: Context) : KeyOutput {
    private val vibrator = context.getSystemService(Vibrator::class.java)
    private val audio = context.getSystemService(AudioManager::class.java)

    private var pool: SoundPool? = null
    private var sound = 0

    /**
     * A click of our own (tools/key_click.py): Android's, playSoundEffect(),
     * stayed silent on a phone where nothing was muted. It plays as a touch
     * sound does, at the system volume.
     */
    override fun load(on: Boolean) {
        pool?.release()
        pool = null
        if (!on) return
        val ready = CountDownLatch(1)
        pool = SoundPool.Builder().setMaxStreams(2).setAudioAttributes(TOUCH).build().apply {
            setOnLoadCompleteListener { _, _, _ -> ready.countDown() }
            sound = load(context, R.raw.key_click, 1)
        }
        // We are on the feedback's own thread: the first key after this one sounds.
        ready.await(1, TimeUnit.SECONDS)
    }

    override fun ringerMode() = audio.ringerMode

    override fun click() {
        pool?.play(sound, VOLUME, VOLUME, 1, 0, 1f)
    }

    override fun buzz() = vibrate(VibrationEffect.createOneShot(PRESS_MS, VibrationEffect.DEFAULT_AMPLITUDE))

    override fun rejected() = vibrate(VibrationEffect.createWaveform(longArrayOf(0, 25, 70, 25), -1))

    private fun vibrate(effect: VibrationEffect) {
        // Said out loud: left to guess, Android took one of the two for something else.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH))
        } else if (Settings.System.getInt(context.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) != 0) {
            // Older Androids leave the phone's touch vibration switch to the app.
            vibrator.vibrate(effect, TOUCH)
        }
    }

    private companion object {
        const val PRESS_MS = 15L
        const val VOLUME = 0.5f
        val TOUCH: AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
    }
}
