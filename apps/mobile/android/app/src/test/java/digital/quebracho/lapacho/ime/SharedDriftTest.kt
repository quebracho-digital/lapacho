package digital.quebracho.lapacho.ime

import java.io.File
import java.text.Normalizer
import java.util.Random
import kotlin.math.ln
import org.junit.Assert.assertTrue
import org.junit.Test

/** Keys with few taps, borrowing the drift of the others. Made-up hands typing real words. */
class SharedDriftTest {
    private val rows = listOf("qwertyuiop", "asdfghjklñ", "zxcvbnm")
    private val boxes = rows.flatMapIndexed { r, row ->
        row.mapIndexed { i, c -> KeyBox(c, (if (r == 2) 150f else 0f) + i * 100f, r * 140f, 100f, 140f) }
    }
    private val byKey = boxes.associateBy { it.key }
    private val spaceBar = 262f..758f

    private fun fold(s: String) = s.lowercase().map { if (it == 'ñ') it else Normalizer.normalize("$it", Normalizer.Form.NFD)[0] }.joinToString("")

    private inner class Language(name: String) {
        val uses = HashMap<String, Double>()
        val starts = HashMap<String, Double>()
        init {
            for (l in File("src/main/assets/dict/$name.txt").readLines()) if (!l.startsWith("#") && ' ' in l) {
                val w = fold(l.substringBefore(' '))
                if (w.any { it !in byKey }) continue
                uses.merge(w, l.substringAfter(' ').toDouble(), Double::plus)
                for (n in 1..w.length) starts.merge(w.take(n), l.substringAfter(' ').toDouble(), Double::plus)
            }
        }
        private val words = uses.keys.toList()
        private val sums = DoubleArray(words.size).also { var t = 0.0; words.forEachIndexed { i, w -> t += uses[w]!!; it[i] = t } }
        fun word(r: Random) = words[sums.binarySearch(r.nextDouble() * sums.last()).let { if (it < 0) -it - 1 else it }.coerceAtMost(words.lastIndex)]
        fun spaceOver(word: String, c: Char): Float {
            val w = uses[word] ?: return 0f
            return ln(w / (starts[word + c] ?: return 0f)).toFloat()
        }
    }
    private val languages = listOf("es", "en").associateWith { Language(it) }

    /** Where a hand's taps on a key land, from its centre; ' ' is the space bar. */
    private class Hand(val name: String, val off: (KeyBox?) -> Pair<Float, Float>)
    private val straight = Hand("straight") { 0f to 0f }
    private val high = Hand("high, left on the right") { b -> (if (b != null && b.left >= 500f) -0.12f else 0f) to if (b == null) -0.25f else -0.15f }
    private val odd = Hand("one odd key") { b -> if (b?.key == 'n') -0.3f to 0f else 0f to 0f }
    private val oddE = Hand("odd e") { b -> if (b?.key == 'e') 0.3f to 0.2f else 0f to 0f }

    /** [n] letters typed: what each reads as, calling [each] with the word so far, the key meant, the touch and what it read. */
    private fun type(l: Language, h: Hand, zones: () -> TapZones, n: Int, seed: Long, each: (Char, Float, Float, Char) -> Unit) {
        val r = Random(seed)
        fun g() = SD * r.nextGaussian().toFloat()
        var letters = 0
        while (letters < n) {
            val w = l.word(r)
            for (i in 0..w.length) {
                val b = if (i < w.length) byKey.getValue(w[i]) else null
                val (dx, dy) = h.off(b)
                val x = if (b != null) b.left + (0.5f + dx + g()) * 100f else (510f + 100f * r.nextGaussian().toFloat()).coerceIn(spaceBar)
                val y = (b?.top ?: 420f) + (0.5f + dy + g()) * 140f
                val landed = boxes.firstOrNull { it.holds(x, y) }
                val got = when {
                    landed != null -> zones().read(P, w.take(i), landed, x, y, boxes, landed.top == 280f, l.starts::containsKey, l.uses::containsKey, null, l::spaceOver)
                    y >= 420f && x in spaceBar -> ' '
                    else -> continue // off the letters: the same for all
                }
                each(b?.key ?: ' ', x, y, got)
                if (b != null) letters++
            }
        }
    }

    /** Wrong keys in 1000 taps, after learning from [taps] letters: only those that came out right teach. */
    private fun wrong(l: Language, h: Hand, taps: Int): Float {
        var bad = 0; var all = 0
        for (seed in 1L..HANDS) {
            val zones = TapZones()
            if (taps > 0) type(l, h, { zones }, taps, seed) { c, x, y, got ->
                if (got == c) zones.add(P, listOf(byKey[c]?.let { Tap(c, it.dx(x), it.dy(y)) } ?: Tap(' ', 0f, (y - 420f) / 140f - 0.5f)))
            }
            type(l, h, { zones }, 1_500, 100 + seed) { c, _, _, got -> all++; if (got != c) bad++ }
        }
        return 1000f * bad / all
    }

    @Test fun aFewHundredTapsAreEnoughForAHandThatDrifts() {
        for ((name, l) in languages) {
            val before = wrong(l, high, 0)
            val after = wrong(l, high, 300)
            println("drift $name: %.1f -> %.1f wrong in 1000".format(before, after))
            assertTrue("$name: $before -> $after", after < 0.6 * before)
        }
    }

    @Test fun aHandWithoutDriftOrWithOneOddKeyIsNoWorse() {
        for ((name, l) in languages) for (h in listOf(straight, odd, oddE)) {
            val before = wrong(l, h, 0)
            val after = wrong(l, h, 300)
            println("drift $name ${h.name}: %.1f -> %.1f wrong in 1000".format(before, after))
            assertTrue("$name ${h.name}: $before -> $after", after < 1.05 * before)
        }
    }

    private companion object {
        const val P = "P"
        const val SD = 0.2f
        const val HANDS = 12L
    }
}
