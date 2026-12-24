package digital.quebracho.lapacho

import digital.quebracho.lapacho.ime.Tap
import digital.quebracho.lapacho.ime.TapZones
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class TapLearningTest {
    @get:Rule val tmp = TemporaryFolder()
    private val store by lazy { TapStore(tmp.root) }
    private val now = 1_800_000_000_000L
    private fun some() = TapZones().apply { add("P", List(60) { Tap('o', 0.1f, 0f) }) }

    /** Bytes in every file there is; the lock file is always empty. */
    private fun stored() = tmp.root.listFiles()!!.sumOf { it.length() }

    @Test fun neverInAPrivateField() {
        store.start(now)
        assertTrue(store.load().learnsIn(privateField = false, now = now))
        assertFalse(store.load().learnsIn(privateField = true, now = now))
        store.pause(true)
        assertFalse(store.load().learnsIn(privateField = false, now = now))
    }

    /** The mode's file, whole: the switch and the numbers, no other line. */
    @Test fun theFileHasNothingElseInIt() {
        store.start(now)
        store.merge(store.load().until, some())
        val lines = tmp.root.listFiles()!!.single { it.length() > 0 }.readText().trim().lines()
        assertEquals(listOf("#lapacho-taps 1", "until ${now + LEARN_FOR_MS}", "paused 0", "k P o 60 6000 0 600000 0"), lines)
    }

    @Test fun theAppHasNoNetwork() {
        assertFalse(java.io.File("src/main/AndroidManifest.xml").readText().contains("android.permission.INTERNET"))
    }

    /** allowBackup=false does not stop a phone-to-phone transfer on every phone since Android 12. */
    @Test fun nothingMovesToAnotherPhone() {
        assertTrue(java.io.File("src/main/AndroidManifest.xml").readText().contains("android:dataExtractionRules=\"@xml/data_extraction_rules\""))
        val rules = java.io.File("src/main/res/xml/data_extraction_rules.xml").readText()
        for (part in listOf("cloud-backup", "device-transfer")) for (domain in listOf("root", "file", "database", "sharedpref", "external")) {
            assertTrue("$part $domain", rules.substringAfter("<$part>").substringBefore("</$part>").contains("<exclude domain=\"$domain\" path=\".\" />"))
        }
    }

    @Test fun offUntilTurnedOn() {
        assertFalse(store.load().isOn(now))
        assertFalse(store.merge(store.load().until, some()))
        assertEquals("wrote with the mode off", 0, stored())
    }

    @Test fun offByItselfAfterSevenDays() {
        store.start(now)
        assertTrue(store.load().isOn(now))
        assertTrue(store.load().isOn(now + LEARN_FOR_MS - 1))
        assertFalse(store.load().isOn(now + LEARN_FOR_MS))
        // A clock set back must not stretch it.
        assertFalse(store.load().isOn(now - 1))
    }

    @Test fun pauseStopsAndKeepsTheNumbers() {
        store.start(now)
        assertTrue(store.merge(store.load().until, some()))
        store.pause(true)
        assertFalse(store.load().isOn(now + 1))
        assertEquals(60, store.load().zones.count())
        store.pause(false)
        assertTrue(store.load().isOn(now + 1))
    }

    @Test fun whatWasLearnedOutlivesTheMode() {
        store.start(now)
        store.merge(store.load().until, some())
        assertEquals(60, store.load().zones.count())
        store.start(now + 2 * LEARN_FOR_MS)
        assertEquals(60, store.load().zones.count())
    }

    @Test fun deleteAllLeavesNothingAndNothingComesBack() {
        store.start(now)
        val session = store.load().until
        store.merge(session, some())
        store.deleteAll()
        assertEquals(0, stored())
        // The keyboard still held taps from before.
        assertFalse(store.merge(session, some()))
        store.start(now + 5)
        assertFalse(store.merge(session, some()))
        assertTrue(store.load().zones.isEmpty())
    }
}
