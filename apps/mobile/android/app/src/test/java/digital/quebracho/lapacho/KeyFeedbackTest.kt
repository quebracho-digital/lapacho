package digital.quebracho.lapacho

import android.media.AudioManager.RINGER_MODE_NORMAL
import android.media.AudioManager.RINGER_MODE_SILENT
import android.media.AudioManager.RINGER_MODE_VIBRATE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyFeedbackTest {
    @Test fun vibratesAndIsQuietUntilToldOtherwise() {
        assertEquals(FeedbackPrefs(vibrate = true, sound = false), FeedbackPrefs.read { null })
        assertEquals(FeedbackPrefs(vibrate = true, sound = false), FeedbackPrefs.read { "garbage" })
        val stored = mapOf(FeedbackPrefs.VIBRATE_KEY to "false", FeedbackPrefs.SOUND_KEY to "true")
        assertEquals(FeedbackPrefs(vibrate = false, sound = true), FeedbackPrefs.read(stored::get))
    }

    @Test fun aSilencedPhoneStaysSilent() {
        val on = FeedbackPrefs(sound = true)
        assertTrue(on.sounds(RINGER_MODE_NORMAL))
        assertFalse(on.sounds(RINGER_MODE_VIBRATE))
        assertFalse(on.sounds(RINGER_MODE_SILENT))
        assertFalse(FeedbackPrefs(sound = false).sounds(RINGER_MODE_NORMAL))
    }

    @Test fun saysWhenThePhoneIsWhatSilencesIt() {
        assertFalse(FeedbackPrefs.silenced(RINGER_MODE_NORMAL, systemVolume = 5, muted = false))
        assertTrue(FeedbackPrefs.silenced(RINGER_MODE_SILENT, systemVolume = 0, muted = true)) // also Do Not Disturb
        assertTrue(FeedbackPrefs.silenced(RINGER_MODE_VIBRATE, systemVolume = 0, muted = true))
        assertTrue(FeedbackPrefs.silenced(RINGER_MODE_NORMAL, systemVolume = 0, muted = false))
        assertTrue(FeedbackPrefs.silenced(RINGER_MODE_NORMAL, systemVolume = 5, muted = true))
    }
}
