package digital.quebracho.lapacho.ime

import digital.quebracho.lapacho.FeedbackPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TouchTrailTest {
    @Test fun showsWhereTheFingerWasInAnOrdinaryField() {
        assertTrue(TouchTrail.shows(on = true, privateField = false, animations = true))
    }

    /** Whoever looks on would read the password off the drops. */
    @Test fun neverInAPrivateField() {
        assertFalse(TouchTrail.shows(on = true, privateField = true, animations = true))
    }

    @Test fun notWhenSwitchedOffNorOnAPhoneWithoutAnimations() {
        assertFalse(TouchTrail.shows(on = false, privateField = false, animations = true))
        assertFalse(TouchTrail.shows(on = true, privateField = false, animations = false))
    }

    /** Full as the finger leaves, still easy to see halfway, gone at the end. */
    @Test fun fadesOutWithoutComingBack() {
        assertEquals(1f, TouchTrail.strength(0f), 0f)
        assertTrue(TouchTrail.strength(0.5f) > 0.5f)
        assertEquals(0f, TouchTrail.strength(1f), 0f)
        val steps = (0..20).map { TouchTrail.strength(it / 20f) }
        assertEquals(steps.sortedDescending(), steps)
    }

    @Test fun theSwitchIsOnUntilToldOtherwise() {
        assertTrue(FeedbackPrefs.read { null }.trail)
        assertFalse(FeedbackPrefs.read(mapOf(FeedbackPrefs.TRAIL_KEY to "false")::get).trail)
    }
}
