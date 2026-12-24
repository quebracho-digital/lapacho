package digital.quebracho.lapacho.ime

import java.io.File
import java.util.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TapZonesTest {
    private val rows = listOf("qwertyuiop", "asdfghjklñ", "zxcvbnm")
    private val boxes = rows.flatMapIndexed { r, row ->
        row.mapIndexed { i, c -> KeyBox(c, (if (r == 2) 150f else 0f) + i * 100f, r * 140f, 100f, 140f) }
    }
    private fun box(c: Char) = boxes.first { it.key == c }

    /** Types [text] on the learning keyboard, every tap [dx], [dy] keys off centre. */
    private fun learn(text: String, zones: TapZones = TapZones(), dx: Float = 0.1f, dy: Float = 0.1f, knows: (String) -> Boolean = { true }): TapZones {
        val word = TapWord()
        for (w in text.split(" ")) {
            for (c in w) word.typed(c, dx, dy)
            zones.add("P", word.done(w, knows))
            word.space(dy)
        }
        return zones
    }

    private var lastTyped = ' '
    private fun TapWord.typed(c: Char, dx: Float, dy: Float) = box(c).let {
        lastTyped = c
        typed(c, it.left + (0.5f + dx) * it.width, it.top + (0.5f + dy) * it.height, boxes)
    }

    // What a finished word teaches, once the next one starts.
    private fun TapWord.done(w: String, knows: (String) -> Boolean): List<Tap> { finished(w, ' ', knows); return settle() }

    /** Backspace after [text]: nothing given, the letter just typed. */
    private fun TapWord.back(text: String = "") { if (text.isEmpty()) deleted(lastTyped) else for (c in text.reversed()) deleted(c) }

    // --- What is stored ---

    @Test fun theFileHoldsOnlyNumbersPerKey() {
        val zones = learn("mi clave secreta es perro verde")
        assertTrue(zones.count() > 0)
        val line = Regex("""k P [a-zñ_]( -?\d+){5}|m P [a-zñ] [a-zñ]( -?\d+){5}""")
        for (l in zones.write().trim().lines()) assertTrue(l, line.matches(l))
        for (w in listOf("mi", "clave", "secreta", "perro", "verde")) assertFalse(w, w in zones.write() || w in zones.report())
    }

    /** The same letters as other words, in another order, leave the same file byte for byte: it cannot tell what was typed. */
    @Test fun differentTextsWithTheSameLettersLeaveTheSameFile() {
        val one = learn("roma pesa caso").write()
        assertTrue(one.isNotEmpty())
        assertEquals(one, learn("saco amor sepa").write())
        assertEquals(one, learn("cosa apes mora").write())
    }

    @Test fun aWordTheKeyboardDoesNotKnowLeavesNothing() {
        assertTrue(learn("hunter perez", knows = { false }).isEmpty())
        // One unknown word among known ones takes only itself out.
        assertEquals(learn("hola").write().lines().count { it.startsWith("k P h") }, 1)
        assertFalse(learn("hola wxk", knows = { it == "hola" }).write().contains("k P w"))
    }

    @Test fun aWordNotTypedKeyByKeyLeavesNothing() {
        val word = TapWord()
        for (c in "hol") word.typed(c, 0f, 0f)
        assertTrue(word.done("hola", { true }).isEmpty()) // completed from the strip
        for (c in "hola") word.typed(c, 0f, 0f)
        word.clear()
        assertTrue(word.done("hola", { true }).isEmpty())
    }

    /** "hol" finished from the strip, then "va": the first word's letters must not spoil, or join, the second. */
    @Test fun aNewWordStartsClean() {
        val word = TapWord()
        for (c in "hol") word.typed(c, 0f, 0f)
        word.startWord()
        for (c in "vaca") word.typed(c, 0f, 0f)
        assertEquals("vaca", word.done("vaca", { true }).joinToString("") { it.key.toString() })
    }

    @Test fun finishingForgetsTheWord() {
        val word = TapWord()
        for (c in "hola") word.typed(c, 0f, 0f)
        assertEquals(4, word.done("hola", { true }).size)
        assertTrue(word.done("hola", { true }).isEmpty())
    }

    @Test fun whatIsWrittenReadsBackTheSame() {
        val zones = learn("hola como va", dx = -0.123f, dy = 0.3f)
        assertTrue(zones.count() > 0)
        assertEquals(zones.write(), TapZones.read(zones.write()).write())
        assertTrue(TapZones.read("garbage\nk P\nk P a x y\nm P a b 1 2 3").isEmpty())
        val sum = TapZones().apply { add(zones); add(zones) }
        assertEquals(2 * zones.count(), sum.count())
    }

    // --- Misses ---

    @Test fun aLetterDeletedForItsNeighbourIsAMiss() {
        val word = TapWord()
        word.typed('c', 0f, 0f)
        word.typed('p', -0.4f, 0f)
        word.back()
        for (c in "omo") word.typed(c, 0f, 0f)
        val taps = word.done("como", { true })
        val miss = taps.single { it.insteadOf != null }
        assertEquals('p', miss.insteadOf)
        assertEquals('o', miss.key)
        assertEquals(0.6f, miss.dx, 0.001f) // measured from the key that was meant
        assertEquals(5, taps.size)
    }

    @Test fun aLetterDeletedForAFarOneIsAChangeOfMind() {
        val word = TapWord()
        word.typed('q', 0f, 0f)
        word.back()
        for (c in "como") word.typed(c, 0f, 0f)
        assertTrue(word.done("como", { true }).none { it.insteadOf != null })
    }

    // --- Whole corrected words ---

    private val spanish = setOf("como", "hola", "canción", "cono", "casa", "gato", "no", "mi")
    // Off centre: a tap in the middle of a key is no slip.
    private fun TapWord.write(w: String) { for (c in w) typed(c, 0.3f, 0f) }
    private fun List<Tap>.pairs() = filter { it.insteadOf != null }.map { "${it.insteadOf}>${it.key}" }

    /** "cpmo ", noticed after the space: back to the p and on again. */
    @Test fun aWordCorrectedAfterTheSpaceTeachesTheKeyThatWasMeant() {
        val word = TapWord()
        word.typed('c', 0f, 0f)
        word.typed('p', -0.4f, 0f)
        word.write("mo")
        word.finished("cpmo", ' ', spanish::contains)
        word.space(0f)
        word.back("pmo ")
        word.write("omo")
        val taps = word.done("como", spanish::contains)
        assertEquals(listOf("p>o"), taps.pairs())
        assertEquals(0.6f, taps.single { it.insteadOf != null }.dx, 0.001f)
        assertEquals("como", taps.filter { it.insteadOf == null }.joinToString("") { it.key.toString() })
    }

    @Test fun aWordDeletedWholeAndTypedAgainTeachesToo() {
        val word = TapWord()
        word.write("cpmi")
        word.finished("cpmi", ' ', spanish::contains)
        word.space(0f)
        word.back("cpmi ")
        assertTrue(word.startWord().isEmpty())
        word.write("como")
        assertEquals(listOf("p>o", "i>o"), word.done("como", spanish::contains).pairs())
    }

    @Test fun aCorrectionPickedFromTheStripTeachesOnlyTheWrongKeys() {
        val word = TapWord()
        word.write("canciin")
        word.replaced("canciin", "canción", spanish::contains)
        val taps = word.settle()
        assertEquals(listOf("i>o"), taps.pairs())
        assertEquals(1, taps.size)
    }

    /** "cono" is a word, but it was a slip: it must not teach that the n was right. */
    @Test fun aKnownWordThatGetsCorrectedCountsOnce() {
        val word = TapWord()
        word.write("cono")
        word.finished("cono", ' ', spanish::contains)
        word.space(0f)
        word.back("no ")
        word.write("mo")
        val taps = word.done("como", spanish::contains)
        assertEquals(listOf("n>m"), taps.pairs())
        assertEquals(4, taps.count { it.insteadOf == null })
        assertFalse(taps.any { it.key == 'n' })
    }

    /** 🌐 in the middle of a word: a Hebrew letter has no key on the Spanish layout. */
    @Test fun aLetterFromAnotherLayoutTeachesNothing() {
        val word = TapWord()
        word.typed('c', 0f, 0f)
        word.typed('ש', 10f, 10f, listOf(KeyBox('ש', 0f, 0f, 100f, 140f)))
        word.write("mo")
        word.replaced("cשmo", "como", spanish::contains)
        assertEquals(emptyList<String>(), word.settle().pairs())
    }

    @Test fun aLetterLeftOutOrDoubledIsNotAMiss() {
        for (draft in listOf("cmo", "coomo", "ccomo")) {
            val word = TapWord()
            word.write(draft)
            word.replaced(draft, "como", spanish::contains)
            assertEquals(draft, emptyList<String>(), word.settle().pairs())
        }
    }

    /** Another word, not the same one better typed: too many letters, far keys, or too short to tell. */
    @Test fun aChangeOfMindTeachesNothing() {
        for ((draft, final) in listOf("hola" to "como", "xpmi" to "como", "casa" to "gato", "mi" to "no")) {
            val word = TapWord()
            word.write(draft)
            word.back(draft)
            word.write(final)
            assertEquals("$draft $final", emptyList<String>(), word.done(final, spanish::contains).pairs())
        }
    }

    /** A password in an ordinary field, corrected on the way: no known word, no trace. */
    @Test fun aCorrectedPasswordTeachesNothing() {
        val word = TapWord()
        word.write("hunterqx")
        word.back("qx")
        word.write("wx")
        assertTrue(word.done("hunterwx", spanish::contains).isEmpty())
        word.write("xkpq")
        word.finished("xkpq", ' ', spanish::contains)
        word.back("q ")
        word.write("w")
        assertTrue(word.done("xkpw", spanish::contains).isEmpty())
    }

    /** v for b, hit in the middle: spelling, which says nothing about where the border is. */
    @Test fun aWrongLetterHitInItsCentreIsNotAMiss() {
        val word = TapWord()
        for (c in "cpmo") word.typed(c, 0.1f, -0.1f)
        word.back("pmo")
        word.write("omo")
        assertEquals(emptyList<String>(), word.done("como", spanish::contains).pairs())
    }

    /** Types [text] as the keyboard sees it, with every letter sequence a known word: what would be learned. */
    private fun learnedFrom(text: String): Int {
        val word = TapWord()
        var taps = 0
        for ((i, ch) in text.withIndex()) {
            val c = ch.lowercaseChar()
            if (c.isLetter()) {
                if (i == 0 || !text[i - 1].isLetter()) taps += word.startWord().size
                word.typed(c, 0.3f, 0f)
            } else word.finished(text.take(i), ch) { true }
        }
        return taps + word.settle().size
    }

    /** In an ordinary field, even if every piece of it is in the dictionary. */
    @Test fun aPasswordTypedInAnOrdinaryFieldTeachesNothing() {
        val r = Random(3)
        val chars = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789#$%&*+-_/=@!?.,:"
        repeat(2000) {
            // All letters would be one word here, where every word is known; in a real dictionary it is none.
            val p = String(CharArray(12 + r.nextInt(5)) { chars[r.nextInt(chars.length)] }) + r.nextInt(10)
            assertEquals(p, 0, learnedFrom(p))
            assertEquals(p, 0, learnedFrom("$p\n"))
        }
        for (p in listOf("perro2024! ", "perro.gato ", "Perro-Gato ", "2perro ", "perro!!9 ", "clave#", "como!", "de ")) {
            assertEquals(p, 0, learnedFrom(p))
        }
        assertEquals(4, learnedFrom("como "))
        assertEquals(8, learnedFrom("¿como, casa?\n"))
    }

    /** The cursor went somewhere else: what is deleted there is not what was typed. */
    @Test fun aDeletionElsewhereForgetsEverything() {
        val word = TapWord()
        word.write("cpmo")
        word.back("x")
        word.write("omo")
        assertTrue(word.done("como", spanish::contains).isEmpty())
        word.write("como")
        word.finished("como", ' ', spanish::contains)
        word.space(0f)
        word.back("a ")
        assertTrue(word.settle().isEmpty())
    }

    /** What is written after a correction is per-key numbers: neither word, and no more pairs than were mixed up. */
    @Test fun aCorrectionLeavesNoWordBehind() {
        val word = TapWord()
        word.write("cpmo")
        word.finished("cpmo", ' ', spanish::contains)
        word.space(0f)
        word.back("cpmo ")
        word.write("como")
        val zones = TapZones().apply { add("P", word.done("como", spanish::contains)) }
        val out = zones.write()
        assertEquals(listOf("k P c", "k P m", "k P o", "m P p o"), out.trim().lines().map { it.replace(Regex("""( -?\d+){5}$"""), "") })
        for (w in listOf("como", "cpmo")) assertFalse(w in out || w in zones.report())
        assertTrue(word.settle().isEmpty())
    }

    // --- The zones ---

    private fun TapZones.readAt(c: Char, dx: Float, dy: Float, word: String = "", overSpace: Boolean = false, fits: (String) -> Boolean = { true }) =
        box(c).let { read("P", word, it, it.left + (0.5f + dx) * it.width, it.top + (0.5f + dy) * it.height, boxes, overSpace, fits, fits) }

    @Test fun withFewTapsTheKeysAreWhereTheyAreDrawn() {
        val few = learn("oooo", dx = 0.3f)
        for (b in boxes) for (d in listOf(-0.49f, 0f, 0.49f)) {
            assertEquals(b.key, few.readAt(b.key, d, 0f))
            assertEquals(b.key, few.readAt(b.key, 0f, d))
        }
    }

    @Test fun aSteadyOffsetMovesTheBorder() {
        val zones = TapZones()
        repeat(200) { learn("ooo", zones, dx = 0.35f, dy = 0f) }
        assertEquals('o', zones.readAt('p', -0.45f, 0f)) // just past the drawn border
        assertEquals('p', zones.readAt('p', -0.2f, 0f)) // well inside p
        assertEquals('q', zones.readAt('q', 0.45f, 0f)) // nowhere near o
        // Another shape of keyboard has learned nothing.
        val p = box('p')
        assertEquals('p', zones.read("L", "", p, p.left + 5f, 70f, boxes, false, { true }, { true }))
    }

    @Test fun theBorderMovesUpAndDownToo() {
        val zones = TapZones()
        repeat(200) { learn("eee", zones, dx = 0f, dy = 0.4f) } // meant for e, landing low
        assertEquals('e', zones.readAt('d', 0f, -0.45f))
        assertEquals('d', zones.readAt('d', 0f, 0f))
    }

    @Test fun theShiftIsCapped() {
        val zones = TapZones()
        repeat(500) { learn("opo", zones, dx = 0.9f, dy = 0f) }
        assertEquals('p', zones.readAt('p', 0f - 0.5f + TapZones.CAP + 0.02f, 0f))
    }

    @Test fun aMovedBorderNeverTurnsALetterThatFitsIntoOneThatDoesNot() {
        val zones = TapZones()
        repeat(200) { learn("ooo", zones, dx = 0.35f, dy = 0f) }
        assertEquals('p', zones.readAt('p', -0.45f, 0f, word = "tiem", fits = { it == "tiemp" }))
    }

    /**
     * What is drawn is what is typed: around its centre a key is itself,
     * whatever the borders learned, the language or the word say.
     */
    @Test fun theCentreOfAKeyIsAlwaysThatKey() {
        val prior = LetterPrior(boxes.associate { it.key to if (it.key in "eao") 12f else 1f })
        for ((dx, dy) in listOf(0.9f to 0.9f, -0.9f to -0.9f, 0.9f to -0.9f, -0.9f to 0.9f, 0f to 0f)) {
            val zones = TapZones()
            repeat(200) { learn("qwertyuiopasdfghjklñzxcvbnm", zones, dx = dx, dy = dy) }
            for (b in boxes) for (x in listOf(-0.14f, 0f, 0.14f)) for (y in listOf(-0.14f, 0f, 0.14f)) {
                // The word fits every key but the one touched, and a space.
                val got = zones.read(
                    "P", "hola", b, b.left + (0.5f + x) * b.width, b.top + (0.5f + y) * b.height, boxes,
                    overSpace = b.top == boxes.last().top, isPrefix = { it != "hola" + b.key }, knows = { true }, prior = prior,
                )
                assertEquals("${b.key} at $x $y, taps off by $dx $dy", b.key, got)
            }
        }
    }

    /** The gap under the paste strip belongs to the top row's keys, and does not move their centres. */
    @Test fun aTapInTheGapOverTheTopRowIsTheKeyBelowIt() {
        val gap = 26f
        val withGap = boxes.map { b -> KeyBox(b.key, b.left, b.top, b.width, b.height, if (b.top == 0f) gap else 0f) }
        val zones = learn("qwertyuiop", TapZones(), dx = 0f, dy = 0f)
        for (b in withGap.filter { it.top == 0f }) {
            val (x, y) = b.at(0.5f, 0f) // the very top of the view
            assertEquals(-gap, y, 0.01f)
            assertEquals(b.key, zones.read("P", "", b, x, y, withGap, false, { true }, { true }))
            val (cx, cy) = b.at(0.5f, (gap + b.height / 2) / (gap + b.height))
            assertEquals(0f, b.dx(cx), 0.001f)
            assertEquals(0f, b.dy(cy), 0.001f)
        }
        val low = withGap.first { it.key == 'z' }
        assertEquals(low.top to low.top + low.height, low.at(0f, 0f).second to low.at(0f, 1f).second)
    }

    // --- Does it help? ---

    /**
     * A typist whose thumbs miss the same way every time (the angle the eye
     * sees the key at), typing real words: the keys they miss are read right
     * more often after learning, and no other key gets worse.
     */
    @Test fun aBiasedTypistMissesLess() = biasedTypist(late = false)

    /** The same hand, but the mistakes are only seen when the word is done. */
    @Test fun aBiasedTypistWhoCorrectsWholeWordsMissesLess() = biasedTypist(late = true)

    private fun biasedTypist(late: Boolean) {
        val dict = File("src/main/assets/dict/es.txt").readLines().filter { !it.startsWith("#") }
            .map { it.substringBefore(' ') }.filter { w -> w.all { c -> boxes.any { it.key == c } } }.take(5000)
        val known = dict.toHashSet()
        val prefixes = HashSet<String>().apply { for (w in dict) for (n in 1..w.length) add(w.take(n)) }
        val bias = mapOf('o' to (0.35f to 0.1f), 'i' to (0.3f to 0f), 'e' to (0f to 0.4f), 'n' to (0.3f to 0f), 'a' to (0.1f to -0.35f))
        val zones = TapZones()

        /** Where a finger going for [c] lands. */
        fun aim(c: Char, r: Random): Pair<Float, Float> {
            val b = box(c)
            val (bx, by) = bias[c] ?: (0f to 0f)
            return b.left + b.width * (0.5f + bx + 0.17f * r.nextGaussian().toFloat()) to
                b.top + b.height * (0.5f + by + 0.17f * r.nextGaussian().toFloat())
        }
        fun type(z: TapZones, before: String, at: Pair<Float, Float>): Char? {
            val landed = boxes.firstOrNull { it.holds(at.first, at.second) } ?: return null
            return z.read("P", before, landed, at.first, at.second, boxes, false, { it in prefixes }, { it in known })
        }
        /** Misreads and taps per key over the same 6000 words. */
        fun misses(z: TapZones): Pair<Map<Char, Int>, Map<Char, Int>> {
            val r = Random(7)
            val wrong = HashMap<Char, Int>()
            val all = HashMap<Char, Int>()
            repeat(6000) {
                val w = dict[(r.nextDouble() * r.nextDouble() * dict.size).toInt()]
                for ((i, c) in w.withIndex()) {
                    val got = type(z, w.take(i), aim(c, r)) ?: continue
                    all.merge(c, 1, Int::plus)
                    if (got != c) wrong.merge(c, 1, Int::plus)
                }
            }
            return wrong to all
        }

        val (before, taps) = misses(TapZones())
        val r = Random(1)
        repeat(3000) {
            val w = dict[(r.nextDouble() * r.nextDouble() * dict.size).toInt()]
            val word = TapWord()
            if (late) {
                // Looks up only after the space, deletes the word and tries again.
                while (true) {
                    var got = ""
                    for (c in w) {
                        val at = aim(c, r)
                        val k = type(zones, got, at) ?: continue
                        word.typed(k, at.first, at.second, boxes)
                        got += k
                    }
                    word.finished(got, ' ') { it in known }
                    word.space(0f)
                    if (got == w) break
                    word.back("$got ")
                }
                zones.add("P", word.settle())
                return@repeat
            }
            for ((i, c) in w.withIndex()) {
                // Wrong letters are deleted and tried again, until the right one.
                while (true) {
                    val at = aim(c, r)
                    val got = type(zones, w.take(i), at) ?: continue
                    word.typed(got, at.first, at.second, boxes)
                    if (got == c) break
                    word.deleted(got)
                }
            }
            zones.add("P", word.done(w) { it in known })
        }
        val (after, _) = misses(zones)

        val biasedBefore = bias.keys.sumOf { before[it] ?: 0 }
        val biasedAfter = bias.keys.sumOf { after[it] ?: 0 }
        println("biased keys, late=$late: $biasedBefore -> $biasedAfter of ${bias.keys.sumOf { taps[it] ?: 0 }}; others: " +
            "${before.filterKeys { it !in bias }.values.sum()} -> ${after.filterKeys { it !in bias }.values.sum()}")
        assertTrue("$biasedBefore -> $biasedAfter", biasedAfter < biasedBefore * 0.6)
        for (c in taps.keys - bias.keys) {
            val worse = ((after[c] ?: 0) - (before[c] ?: 0)) / taps.getValue(c).toFloat()
            assertTrue("$c: ${before[c]} -> ${after[c]} of ${taps[c]}", worse < 0.02f)
        }
    }
}
