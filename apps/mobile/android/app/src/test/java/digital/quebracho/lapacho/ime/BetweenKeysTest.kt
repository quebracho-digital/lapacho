package digital.quebracho.lapacho.ime

import android.text.InputType.TYPE_CLASS_NUMBER
import android.text.InputType.TYPE_CLASS_TEXT
import android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
import android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
import android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
import android.text.InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
import digital.quebracho.lapacho.ime.LapachoIme.Companion.betweenKeys
import digital.quebracho.lapacho.ime.LapachoIme.Companion.isPasswordField
import java.util.Random
import kotlin.math.floor
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BetweenKeysTest {
    @Test fun theLineBetweenTwoKeysIsNeither() {
        for ((fx, fy) in listOf(0.01f to 0.5f, 0.99f to 0.5f, 0.5f to 0.01f, 0.5f to 0.99f)) {
            assertTrue("$fx $fy", betweenKeys(fx, fy, left = true, right = true, above = true))
        }
        for (fx in listOf(0.1f, 0.5f, 0.9f)) for (fy in listOf(0.1f, 0.5f, 0.9f)) {
            assertFalse("$fx $fy", betweenKeys(fx, fy, left = true, right = true, above = true))
        }
    }

    @Test fun anEdgeWithNoNeighbourBelongsToTheKey() {
        assertFalse(betweenKeys(0f, 0.5f, left = false, right = true, above = true))
        assertFalse(betweenKeys(1f, 0.5f, left = true, right = false, above = true))
        assertFalse(betweenKeys(0.5f, -0.2f, left = true, right = true, above = false)) // the gap under the strip
    }

    @Test fun onlyWhereWhatIsTypedMayNotBeSeen() {
        for (v in listOf(TYPE_TEXT_VARIATION_PASSWORD, TYPE_TEXT_VARIATION_WEB_PASSWORD, TYPE_TEXT_VARIATION_VISIBLE_PASSWORD)) {
            assertTrue(isPasswordField(TYPE_CLASS_TEXT or v))
        }
        assertTrue(isPasswordField(TYPE_CLASS_NUMBER or TYPE_NUMBER_VARIATION_PASSWORD))
        assertFalse(isPasswordField(TYPE_CLASS_TEXT))
        assertFalse(isPasswordField(TYPE_CLASS_NUMBER))
    }

    /** Taps scattered around a middle key: few are refused, and many of the wrong ones are among them. */
    @Test fun aSteadyHandIsSeldomRefusedAndMissesLess() {
        for ((spread, most) in listOf(0.17f to 0.02f, 0.2f to 0.045f, 0.27f to 0.12f)) {
            val r = Random(11)
            val taps = 200_000
            var refused = 0
            var wrong = 0
            var wrongBefore = 0
            repeat(taps) {
                val x = 0.5f + spread * r.nextGaussian().toFloat()
                val y = 0.5f + spread * r.nextGaussian().toFloat()
                val no = betweenKeys(x - floor(x), y - floor(y), left = true, right = true, above = true)
                val miss = x < 0 || x >= 1 || y < 0 || y >= 1
                if (no) refused++
                if (miss) { wrongBefore++; if (!no) wrong++ }
            }
            println("password taps, spread $spread: refused ${100f * refused / taps}%, wrong ${100f * wrongBefore / taps}% -> ${100f * wrong / taps}%")
            assertTrue("$spread: $refused", refused < taps * most)
            assertTrue("$spread: $wrongBefore -> $wrong", wrong < wrongBefore * 0.7)
        }
    }
}
