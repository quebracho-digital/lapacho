package digital.quebracho.lapacho.ime

import java.io.File
import java.text.Normalizer
import java.util.Random
import kotlin.math.ln
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A low tap on the bottom row after a short word, with the dictionaries in the app. */
class SpaceOrLetterTest {
    private val rows = listOf("qwertyuiop", "asdfghjklñ", "zxcvbnm")
    private val boxes = rows.flatMapIndexed { r, row ->
        row.mapIndexed { i, c -> KeyBox(c, (if (r == 2) 150f else 0f) + i * 100f, r * 140f, 100f, 140f) }
    }
    // The space bar, a row below, as drawn on a phone.
    private val spaceBar = 262f..758f

    private fun fold(s: String) = s.lowercase().map { if (it == 'ñ') it else Normalizer.normalize("$it", Normalizer.Form.NFD)[0] }.joinToString("")
    private val byLang = listOf("es", "en").associateWith { lang ->
        val lines = File("src/main/assets/dict/$lang.txt").readLines().filter { !it.startsWith("#") && ' ' in it }
        val total = lines.sumOf { it.substringAfter(' ').toDouble() }
        lines.associate { it.substringBefore(' ') to it.substringAfter(' ').toDouble() / total }
    }
    // As the predictor mixes them: the higher frequency of a word in both.
    private val uses = HashMap<String, Double>()
    private val starts = HashMap<String, Double>()
    init {
        val mixed = HashMap<String, Double>()
        for (d in byLang.values) for ((w, f) in d) mixed.merge(w, f, ::maxOf)
        for ((w, f) in mixed) fold(w).let { k ->
            uses.merge(k, f, Double::plus)
            for (n in 1..k.length) starts.merge(k.take(n), f, Double::plus)
        }
    }
    private fun spaceOver(word: String, c: Char): Float {
        val w = uses[word] ?: return 0f
        return ln(w / (starts[word + c] ?: return 0f)).toFloat()
    }

    private fun read(word: String, landed: KeyBox, x: Float, y: Float, weigh: Boolean = true) = TapZones().read(
        "P", word, landed, x, y, boxes, landed.top == 280f, { it in starts }, { it in uses },
        spaceOver = if (weigh) ::spaceOver else { _, _ -> 0f },
    )
    private fun tap(word: String, c: Char, fy: Float) =
        boxes.first { it.key == c }.let { read(word, it, it.left + 50f, it.top + fy * it.height) }

    @Test fun aLowTapAfterAShortWordIsTheSpace() {
        // From the maintainer's own messages: "nobestar", "lanpagina", "sibaogun".
        for ((word, c) in listOf("no" to 'b', "la" to 'n', "si" to 'b')) assertEquals("$word+$c", ' ', tap(word, c, 0.97f))
    }

    @Test fun higherUpItIsTheLetter() {
        for ((word, c) in listOf("no" to 'b', "la" to 'n', "si" to 'b')) {
            for (fy in listOf(0.3f, 0.5f, 0.65f, 0.75f)) assertEquals("$word+$c at $fy", c, tap(word, c, fy))
        }
    }

    @Test fun wordsThatUsuallyGoOnKeepTheirLetter() {
        for ((word, c) in listOf("si" to 'n', "ma" to 'n', "u" to 'n', "co" to 'n', "bi" to 'b', "block" to 'c')) {
            assertEquals("$word+$c", c, tap(word, c, 0.98f))
        }
    }

    @Test fun otherRowsNeverTurnIntoASpace() {
        for (c in "gh") assertEquals(c, tap("no", c, 0.8f))
    }

    /** Words drawn as often as people use them: spaces read as a letter, and letters read as a space. */
    @Test fun moreSpacesAreWonThanLettersLost() {
        for (lang in listOf("es", "en")) for ((sd, high) in listOf(0.2f to 0f, 0.27f to 0f, 0.2f to 0.15f)) {
            val dict = byLang.getValue(lang).entries.map { fold(it.key) to it.value }.filter { (w, _) -> w.all { c -> boxes.any { it.key == c } } }
            val sums = DoubleArray(dict.size)
            var total = 0.0
            dict.forEachIndexed { i, (_, f) -> total += f; sums[i] = total }
            val r = Random(7)
            var spacesBefore = 0; var spacesAfter = 0; var lettersBefore = 0; var lettersAfter = 0; var letters = 0
            fun off() = sd * r.nextGaussian().toFloat()
            repeat(30_000) {
                val at = sums.binarySearch(r.nextDouble() * total).let { if (it < 0) -it - 1 else it }.coerceAtMost(dict.size - 1)
                val w = dict[at].first
                for ((i, c) in w.withIndex()) {
                    val b = boxes.first { it.key == c }
                    if (i == 0 || b.top != 280f) continue
                    val x = b.left + (0.5f + off()) * b.width
                    val y = b.top + (0.5f - high + off()) * b.height
                    if (!b.holds(x, y)) continue
                    letters++
                    if (read(w.take(i), b, x, y, weigh = false) == ' ') lettersBefore++
                    if (read(w.take(i), b, x, y) == ' ') lettersAfter++
                }
                val x = ((spaceBar.start + spaceBar.endInclusive) / 2 + 100f * r.nextGaussian().toFloat()).coerceIn(spaceBar)
                val y = 420f + (0.5f - high + off()) * 140f
                val landed = boxes.firstOrNull { it.top == 280f && it.holds(x, y) } ?: return@repeat
                if (read(w, landed, x, y, weigh = false) != ' ') spacesBefore++
                if (read(w, landed, x, y) != ' ') spacesAfter++
            }
            println("space $lang sd=$sd high=$high: spaces missed $spacesBefore -> $spacesAfter of 30000; letters lost $lettersBefore -> $lettersAfter of $letters")
            assertTrue("$lang $sd", spacesAfter + lettersAfter < 0.75 * (spacesBefore + lettersBefore))
            assertTrue("$lang $sd", lettersAfter - lettersBefore < 0.002 * letters)
        }
    }
}
