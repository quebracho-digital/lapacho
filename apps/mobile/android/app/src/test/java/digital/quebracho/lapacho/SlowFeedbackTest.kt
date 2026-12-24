package digital.quebracho.lapacho

import android.media.AudioManager
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit.SECONDS
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A phone whose vibrator takes its time must not hold the letters back. */
class SlowFeedbackTest {
    /** Stuck in its first buzz until [go]. */
    private class StuckPhone : KeyOutput {
        val started = CountDownLatch(1)
        val go = CountDownLatch(1)
        val ticks = CountDownLatch(1)
        val buzzes = AtomicInteger()
        val clicks = AtomicInteger()
        val loads = AtomicInteger()
        val unloads = AtomicInteger()
        override fun load(on: Boolean) { if (on) loads.incrementAndGet() else unloads.incrementAndGet() }
        override fun ringerMode() = AudioManager.RINGER_MODE_NORMAL
        override fun click() { clicks.incrementAndGet() }
        override fun buzz() {
            buzzes.incrementAndGet()
            started.countDown()
            go.await(3, SECONDS)
        }
        override fun rejected() = ticks.countDown()
    }

    private val phone = StuckPhone()
    private val feedback = KeyFeedback(phone)

    private fun pressAndGetStuck() {
        val t0 = System.nanoTime()
        feedback.press()
        val ms = (System.nanoTime() - t0) / 1_000_000
        assertTrue("the key waited $ms ms for the vibrator", ms < 1_000)
        assertTrue(phone.started.await(2, SECONDS))
    }

    @Test
    fun aKeyDoesNotWaitForTheVibrator() {
        pressAndGetStuck()
        phone.go.countDown()
    }

    @Test
    fun keysPressedMeanwhileDoNotBuzzLate() {
        pressAndGetStuck()
        repeat(5) { feedback.press() }
        feedback.rejected() // in line behind the first, so its ticks say the rest is over
        phone.go.countDown()
        assertTrue(phone.ticks.await(2, SECONDS))
        assertEquals(1, phone.buzzes.get())
    }

    @Test
    fun aRefusedTapStillTicks() {
        pressAndGetStuck()
        feedback.rejected()
        phone.go.countDown()
        assertTrue(phone.ticks.await(2, SECONDS))
    }

    @Test
    fun theSoundIsLoadedOnlyIfItIsOn() {
        feedback.prefs = FeedbackPrefs(sound = false)
        feedback.rejected()
        assertTrue(phone.ticks.await(2, SECONDS))
        assertEquals(0, phone.loads.get())
        // Once, however many times the keyboard opens; and let go when switched off.
        repeat(3) { feedback.prefs = FeedbackPrefs(vibrate = false, sound = true) }
        feedback.prefs = FeedbackPrefs(vibrate = false, sound = false)
        val until = System.nanoTime() + SECONDS.toNanos(2)
        while (phone.unloads.get() == 0 && System.nanoTime() < until) Thread.sleep(5)
        assertEquals(1, phone.loads.get())
        assertEquals(1, phone.unloads.get())
    }

    /** Ticking the box loads the sound first: that must not swallow the sample. */
    @Test
    fun theSampleIsAlwaysPlayed() {
        pressAndGetStuck()
        feedback.sample(FeedbackPrefs(vibrate = false, sound = true))
        feedback.prefs = FeedbackPrefs(vibrate = true)
        feedback.rejected()
        phone.go.countDown()
        assertTrue(phone.ticks.await(2, SECONDS))
        assertEquals(1, phone.clicks.get())
    }

    @Test
    fun switchedOffNothingIsAskedOfThePhone() {
        feedback.prefs = FeedbackPrefs(vibrate = false, sound = false)
        feedback.press()
        feedback.rejected()
        Thread.sleep(100)
        assertEquals(0, phone.buzzes.get() + phone.clicks.get())
        assertEquals(1, phone.ticks.count)
    }
}
