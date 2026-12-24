package digital.quebracho.lapacho.ime

import android.text.InputType.TYPE_CLASS_NUMBER
import android.text.InputType.TYPE_CLASS_TEXT
import android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
import android.text.InputType.TYPE_TEXT_VARIATION_URI
import android.text.InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS
import java.io.File
import java.util.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LetterPriorTest {
    private fun asset(p: String) = File("src/main/assets/$p").readText()
    private val rows = listOf("qwertyuiop", "asdfghjklñ", "zxcvbnm")
    private val boxes = rows.flatMapIndexed { r, row ->
        row.mapIndexed { i, c -> KeyBox(c, (if (r == 2) 150f else 0f) + i * 100f, r * 140f, 100f, 140f) }
    }

    /** Misreads and taps per letter, for words drawn as often as people use them. */
    private fun type(lang: String, prior: LetterPrior?, sd: Float, n: Int = 20000): Pair<Map<Char, Int>, Map<Char, Int>> {
        val dict = words(lang)
        val sums = DoubleArray(dict.size)
        var total = 0.0
        dict.forEachIndexed { i, (_, f) -> total += f; sums[i] = total }
        val r = Random(7)
        val wrong = HashMap<Char, Int>()
        val all = HashMap<Char, Int>()
        repeat(n) {
            val at = sums.binarySearch(r.nextDouble() * total).let { if (it < 0) -it - 1 else it }.coerceAtMost(dict.size - 1)
            val w = dict[at].first
            for ((i, c) in w.withIndex()) {
                val b = boxes.first { it.key == c }
                val x = b.left + b.width * (0.5f + sd * r.nextGaussian().toFloat())
                val y = b.top + b.height * (0.5f + sd * r.nextGaussian().toFloat())
                val landed = boxes.firstOrNull { it.holds(x, y) } ?: continue
                all.merge(c, 1, Int::plus)
                if (TapZones().read("P", w.take(i), landed, x, y, boxes, false, { it in prefixes }, { it in known }, prior) != c) wrong.merge(c, 1, Int::plus)
            }
        }
        return wrong to all
    }
    /** The dictionary's words with how often each is used, those our keys can type. */
    private fun load(lang: String) = asset("dict/$lang.txt").lines().filter { !it.startsWith("#") && ' ' in it }
        .map { it.split(' ').let { (w, f) -> w.lowercase() to f.toDouble() } }
        .filter { (w, _) -> w.all { c -> boxes.any { it.key == c } } }
    private val byLang = listOf("es", "en").associateWith(::load)
    private fun words(lang: String) = byLang.getValue(lang)
    private val known = byLang.values.flatten().map { it.first }.toHashSet()
    private val prefixes = HashSet<String>().apply { for (w in known) for (n in 1..w.length) add(w.take(n)) }

    private val prior = LetterPrior.of(listOf(asset("letters/es.txt"), asset("letters/en.txt")))!!

    private fun readAt(c: Char, fx: Float, zones: TapZones = TapZones()) = boxes.first { it.key == c }.let { b ->
        zones.read("P", "", b, b.left + fx * b.width, b.top + b.height / 2, boxes, false, { true }, { true }, prior)
    }

    @Test fun onlyTheDoubtfulStripMoves() {
        assertEquals('o', readAt('p', 0.03f))
        assertEquals('p', readAt('p', LetterPrior.STRIP + 0.01f))
        // Away from the edges every key is itself, whatever its neighbours.
        for (b in boxes) for (fx in listOf(LetterPrior.STRIP + 0.01f, 0.5f, 1 - LetterPrior.STRIP - 0.01f)) assertEquals(b.key, readAt(b.key, fx))
    }

    @Test fun rareLettersKeepTheirWholeKey() {
        for (c in "wkxqzj") for (fx in listOf(0.01f, 0.99f)) assertEquals(c, readAt(c, fx))
    }

    @Test fun theUsersOwnTapsTakeOver() {
        // Many taps on o and p, dead centre: this user does not need the push.
        val zones = TapZones().apply { add("P", List(3000) { Tap('o', 0f, 0f) } + List(3000) { Tap('p', 0f, 0f) }) }
        assertEquals('p', readAt('p', 0.02f, zones))
    }

    @Test fun offWhereTextIsNotProse() {
        assertTrue(LetterPrior.fits(TYPE_CLASS_TEXT))
        for (v in listOf(TYPE_TEXT_VARIATION_URI, TYPE_TEXT_VARIATION_EMAIL_ADDRESS, TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS)) {
            assertFalse(LetterPrior.fits(TYPE_CLASS_TEXT or v))
        }
        assertFalse(LetterPrior.fits(TYPE_CLASS_NUMBER))
        assertNull(LetterPrior.of(emptyList()))
        assertNull(LetterPrior.of(listOf("#lapacho-letters 1", "garbage")))
    }

    /** Both languages active, as shipped; taps scattered evenly, no learned offset. */
    @Test fun fewerMissesAndRareLettersNoWorse() {
        for (lang in listOf("es", "en")) for (sd in listOf(0.2f, 0.27f)) {
            val (before, all) = type(lang, null, sd)
            val (after, _) = type(lang, prior, sd)
            println("letters $lang sd=$sd: ${before.values.sum()} -> ${after.values.sum()} of ${all.values.sum()}")
            assertTrue("$lang $sd", after.values.sum() < before.values.sum() * 0.96)
            for (c in "wkxqzjñ") assertTrue("$lang $c", (after[c] ?: 0) <= (before[c] ?: 0))
            // The price: letters in the middle (f, y, b) lose a little to commoner neighbours.
            for (c in all.keys) {
                val worse = ((after[c] ?: 0) - (before[c] ?: 0)) / all.getValue(c).toFloat()
                assertTrue("$lang $c: +$worse", worse < 0.04f)
            }
        }
    }
}
