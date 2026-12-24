package digital.quebracho.lapacho.ime

import digital.quebracho.lapacho.ime.LapachoIme.Companion.KEY_GAPS
import digital.quebracho.lapacho.ime.LapachoIme.Companion.KEY_HEIGHTS
import digital.quebracho.lapacho.ime.LapachoIme.Companion.KEY_TEXT_DP
import digital.quebracho.lapacho.ime.LapachoIme.Companion.nextStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeySizeTest {
    @Test fun eachTapIsTheNextSizeAndTheLastGoesBackToTheFirst() {
        for (sizes in listOf(KEY_HEIGHTS, KEY_GAPS)) {
            assertEquals(sizes.drop(1) + sizes[0], sizes.map { nextStep(sizes, it) })
            // A value from another version, or edited by hand.
            assertEquals(sizes[0], nextStep(sizes, 7f))
        }
    }

    /** Ten keys across a 360 dp phone, the narrow end of what is common. */
    @Test fun aLetterFitsItsKeyWithTheWidestGap() {
        assertTrue(360f / 10 - KEY_GAPS.last() > KEY_TEXT_DP)
        assertTrue(KEY_HEIGHTS.first() + KEY_GAPS.first() - KEY_GAPS.last() > KEY_TEXT_DP)
    }
}
