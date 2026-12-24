package digital.quebracho.lapacho.ime

import digital.quebracho.lapacho.ime.LapachoIme.Companion.meantKey
import digital.quebracho.lapacho.currentWord
import java.text.Normalizer
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sqrt

/**
 * A letter key on screen, in pixels of the rows that hold it. [above] is the
 * gap over the top row, not drawn, whose taps are the key's too.
 */
class KeyBox(val key: Char, val left: Float, val top: Float, val width: Float, val height: Float, val above: Float = 0f) {
    /** Where a touch at [fx], [fy] of the key's view, gap included, is. */
    fun at(fx: Float, fy: Float) = left + fx * width to top - above + fy * (height + above)
    fun dx(x: Float) = (x - left) / width - 0.5f
    fun dy(y: Float) = (y - top) / height - 0.5f
    fun holds(x: Float, y: Float) = x >= left && x < left + width && y >= top && y < top + height
}

/** Where a tap landed, from the centre of [key] in key widths and heights; [insteadOf] is the key it typed first, if that was a miss. */
class Tap(val key: Char, val dx: Float, val dy: Float, val insteadOf: Char? = null)

/**
 * How far from a key's centre its taps land: a count and sums, nothing else.
 * Whole thousandths of a key, so adding the same taps in any order gives the
 * same numbers to the last digit: the order cannot be in them.
 */
data class Offsets(val n: Long = 0, val x: Long = 0, val y: Long = 0, val xx: Long = 0, val yy: Long = 0) {
    operator fun plus(o: Offsets) = Offsets(n + o.n, x + o.x, y + o.y, xx + o.xx, yy + o.yy)
    fun meanX() = if (n == 0L) 0f else x / 1000f / n
    fun meanY() = if (n == 0L) 0f else y / 1000f / n
    fun spreadX() = spread(meanX(), xx)
    fun spreadY() = spread(meanY(), yy)
    private fun spread(mean: Float, squares: Long) =
        if (n == 0L) 0f else sqrt((squares / 1e6f / n - mean * mean).coerceAtLeast(0f))

    companion object {
        fun of(tap: Tap): Offsets {
            val x = (tap.dx * 1000).roundToLong()
            val y = (tap.dy * 1000).roundToLong()
            return Offsets(1, x, y, x * x, y * y)
        }
    }
}

/**
 * What the learning mode knows: for each keyboard shape (a profile: its rows
 * and whether the phone lies on its side) and key, where its taps land, and
 * the same for each pair of keys confused. This is all that is ever written.
 *
 * The angle the eye sees the keys at, and the way a thumb rolls, show up as a
 * steady offset between a key and its taps. Reading it moves the border
 * between two keys, never the drawing: keys that visibly move would undo what
 * the fingers know.
 *
 * ponytail: borders at the midpoint of the two offsets, no per-key spread;
 * the spread is stored, so a weighted border can come later.
 */
class TapZones {
    // "P qwertyuiop/… o" -> its taps, "P … p o" -> typed p, meant o. Sorted, so
    // the file does not say which key was learned first.
    private val keys = sortedMapOf<String, Offsets>()
    private val misses = sortedMapOf<String, Offsets>()

    fun isEmpty() = keys.isEmpty()
    fun count() = keys.values.sumOf { it.n }

    fun add(profile: String, taps: List<Tap>) {
        for (tap in taps) {
            val o = Offsets.of(tap)
            keys.merge("$profile ${name(tap.key)}", o, Offsets::plus)
            if (tap.insteadOf != null) misses.merge("$profile ${name(tap.insteadOf)} ${name(tap.key)}", o, Offsets::plus)
        }
    }

    fun add(other: TapZones) {
        for ((k, o) in other.keys) keys.merge(k, o, Offsets::plus)
        for ((k, o) in other.misses) misses.merge(k, o, Offsets::plus)
    }

    /** One `k profile key …` line per key, one `m profile typed meant …` per pair confused. */
    fun write(): String = lines("k", keys) + lines("m", misses)

    private fun lines(kind: String, of: Map<String, Offsets>) =
        of.entries.joinToString("") { (k, o) -> "$kind $k ${o.n} ${o.x} ${o.y} ${o.xx} ${o.yy}\n" }

    /** The same numbers for a person: per key, taps, mean and spread in percent of a key, right and down positive. */
    fun report(): String {
        val out = StringBuilder()
        for ((profile, entries) in keys.entries.groupBy { it.key.substringBefore(' ') }) {
            out.append(profile).append('\n')
            for ((k, o) in entries) out.append(row(k.substringAfter(' '), o))
            for ((k, o) in misses) if (k.substringBefore(' ') == profile) {
                out.append(row(k.substringAfter(' ').replace(" ", "→"), o))
            }
        }
        return out.toString()
    }

    private fun row(label: String, o: Offsets): String {
        fun pct(f: Float) = "%+d".format((f * 100).roundToInt())
        return "$label  ×${o.n}  ${pct(o.meanX())} ${pct(o.meanY())}  ±${(o.spreadX() * 100).roundToInt()} ±${(o.spreadY() * 100).roundToInt()}\n"
    }

    /**
     * How far off centre [key]'s taps land. Its own taps count as they come;
     * the fewer there are, the more it borrows from the drift the other keys
     * share, and with too few of those it is where it is drawn. A miss counts
     * [MISS_WEIGHT] times: it says where the border is, a clean tap only that
     * the key is around there.
     */
    private fun offset(profile: String, key: Char, boxes: List<KeyBox>): Pair<Float, Float> {
        val name = name(key)
        val own = keys["$profile $name"] ?: Offsets()
        val shared = shared(profile, key, boxes)
        if (own.n < MIN_TAPS && shared == null) return 0f to 0f
        var all = own
        for ((k, o) in misses) if (k.startsWith("$profile ") && k.endsWith(" $name")) {
            repeat(MISS_WEIGHT - 1) { all += o }
        }
        val trust = all.n / (all.n + MIN_TAPS.toFloat())
        val (x, y) = shared ?: (0f to 0f)
        return all.meanX() * trust + x * (1 - trust) to all.meanY() * trust + y * (1 - trust)
    }

    /**
     * The drift the letters other than [key] share, null under [MIN_SHARED]
     * taps: how high from all of them, how far to a side from its half of the
     * keyboard, where the hand is the same. The space bar borrows only the
     * height. No key counts for more than [MIN_TAPS], so that one odd key is
     * not taken for the hand.
     */
    private fun shared(profile: String, key: Char, boxes: List<KeyBox>): Pair<Float, Float>? {
        val me = boxes.firstOrNull { it.key == key }
        val middle = (boxes.minOf { it.left } + boxes.maxOf { it.left + it.width }) / 2
        fun side(b: KeyBox) = b.left + b.width / 2 < middle
        var total = 0L
        var nx = 0f; var x = 0f; var ny = 0f; var y = 0f
        for (b in boxes) {
            val o = keys["$profile ${b.key}"]?.takeIf { b.key != key } ?: continue
            total += o.n
            val w = minOf(o.n, MIN_TAPS.toLong()).toFloat()
            if (me != null && side(b) == side(me)) { nx += w; x += w * o.meanX() }
            ny += w; y += w * o.meanY()
        }
        if (total < MIN_SHARED) return null
        return x / (nx + MIN_TAPS) to y / (ny + MIN_TAPS)
    }

    /** How much [key]'s own taps are believed, 0 to 1. */
    private fun trust(profile: String, key: Char): Float =
        keys["$profile ${name(key)}"]?.n?.takeIf { it >= MIN_TAPS }?.let { it / (it + MIN_TAPS.toFloat()) } ?: 0f

    /**
     * Which key a tap at [x], [y] on [landed] meant: the key whose learned
     * zone holds it, then [meantKey] on where in that zone it is. A moved
     * border never trades a letter that continues the word for one that does not,
     * and in the [CENTRE] of a drawn key nothing here applies: it is that key.
     */
    fun read(
        profile: String, word: String, landed: KeyBox, x: Float, y: Float, boxes: List<KeyBox>, overSpace: Boolean,
        isPrefix: (String) -> Boolean, knows: (String) -> Boolean, prior: LetterPrior? = null,
        spaceOver: (String, Char) -> Float = { _, _ -> 0f },
    ): Char {
        if (abs(landed.dx(x)) <= CENTRE && abs(landed.dy(y)) <= CENTRE) return landed.key
        val off = HashMap<Char, Pair<Float, Float>>()
        fun offsetOf(key: Char) = off.getOrPut(key) { offset(profile, key, boxes) }
        // The language's push fades as the user's own taps take over.
        fun push(a: Char, b: Char) = prior?.let { it.border(a, b) * (1 - minOf(trust(profile, a), trust(profile, b))) } ?: 0f
        fun sideBorder(a: KeyBox, b: KeyBox) = cap((offsetOf(a.key).first + offsetOf(b.key).first) / 2 + push(a.key, b.key))
        fun rowBorder(a: Char, b: Char) = cap((offsetOf(a).second + offsetOf(b).second) / 2 + push(a, b))
        val tops = boxes.map { it.top }.distinct().sorted()
        fun across(from: KeyBox, step: Int): KeyBox? =
            tops.getOrNull(tops.indexOf(from.top) + step)?.let { top -> boxes.firstOrNull { it.top == top && x >= it.left && x < it.left + it.width } }
        fun beside(from: KeyBox, step: Int): KeyBox? =
            boxes.filter { it.top == from.top }.let { row -> row.getOrNull(row.indexOf(from) + step) }

        var key = landed
        val below = across(key, 1)
        val above = across(key, -1)
        val down = landed.dy(y) + 0.5f
        if (below != null && down > 1 + rowBorder(key.key, below.key)) key = below
        else if (above != null && down < rowBorder(above.key, key.key)) key = above
        val along = key.dx(x) + 0.5f
        val right = beside(key, 1)
        val left = beside(key, -1)
        if (right != null && along > 1 + sideBorder(key, right)) key = right
        else if (left != null && along < sideBorder(left, key)) key = left

        val lower = word.lowercase()
        if (key !== landed && !isPrefix(lower + key.key) && isPrefix(lower + landed.key)) key = landed

        // Moved up a row, the tap is no longer over the space bar.
        val spaceBelow = if (key.top == landed.top) overSpace else key.top == tops.last()
        // Where in its own zone the tap is, 0 to 1, for the edge bands.
        val l = beside(key, -1)
        val r = beside(key, 1)
        val from = if (l == null) 0f else sideBorder(l, key)
        val to = 1 + if (r == null) 0f else sideBorder(key, r)
        val top = across(key, -1)?.let { rowBorder(it.key, key.key) } ?: 0f
        val bottom = 1 + (across(key, 1)?.let { rowBorder(key.key, it.key) } ?: if (spaceBelow) rowBorder(key.key, SPACE) else 0f)
        return meantKey(
            word, key.key,
            (key.dx(x) + 0.5f - from) / (to - from), (key.dy(y) + 0.5f - top) / (bottom - top),
            l?.key, r?.key, spaceBelow, isPrefix, knows, spaceOver,
        )
    }

    companion object {
        /** As many taps of its own as this weigh the same as what a key borrows; without that, a key with fewer is where it is drawn. */
        const val MIN_TAPS = 30
        /** Below this many taps on the other letters there is no drift to borrow. */
        const val MIN_SHARED = 100
        /** The most a border moves, in keys: half a key stays the drawn key's whatever was learned. */
        const val CAP = 0.25f
        /** This close to the centre of a key, in keys, a tap is always the key drawn there. */
        const val CENTRE = 0.15f
        private const val MISS_WEIGHT = 3
        const val SPACE = ' '

        private fun cap(f: Float) = f.coerceIn(-CAP, CAP)
        private fun name(key: Char) = if (key == SPACE) '_' else key

        /** What [write] wrote; a line that is anything else is skipped. */
        fun read(text: String): TapZones = TapZones().apply {
            for (line in text.lines()) {
                val f = line.split(' ')
                val names = when (f[0]) { "k" -> 2; "m" -> 3; else -> continue }
                if (f.size != 1 + names + 5) continue
                val n = f.drop(1 + names).map { it.toLongOrNull() }
                if (n.any { it == null } || n[0]!! <= 0) continue
                val into = if (names == 2) keys else misses
                into[f.subList(1, 1 + names).joinToString(" ")] = Offsets(n[0]!!, n[1]!!, n[2]!!, n[3]!!, n[4]!!)
            }
        }
    }
}

/**
 * The taps of the word being typed, in memory only, and of the one before it
 * until the next word starts: backspacing into it to fix it must still count
 * as the correction it is. A word becomes numbers in [TapZones] when it turns
 * out to be one the keyboard knows, typed key by key; the text itself is
 * dropped there and then.
 *
 * A correction is the word as it stood before each run of backspaces (a
 * draft) against the word that came out in the end: see [corrections].
 */
class TapWord {
    private class Raw(val key: Char, val x: Float, val y: Float, val boxes: List<KeyBox>) {
        /** The same touch, as a tap meant for [key]; null if there is no such key. */
        fun on(key: Char, insteadOf: Char? = null): Tap? =
            boxes.firstOrNull { it.key == key }?.let { Tap(key, it.dx(x), it.dy(y), insteadOf) }

        fun centred(): Boolean = on(key)!!.let { abs(it.dx) <= TapZones.CENTRE && abs(it.dy) <= TapZones.CENTRE }
    }

    /** [lead] is the space before the word. */
    private class Word(var lead: Tap? = null, val raw: ArrayList<Raw> = ArrayList(), val drafts: ArrayList<List<Raw>> = ArrayList()) {
        fun text() = raw.joinToString("") { it.key.toString() }
    }

    private var word = Word()
    /** Inside a run of backspaces: its draft is already kept. */
    private var deleting = false

    // The word before the cursor's, the characters typed after it, and what it
    // teaches unless the user goes back into it.
    private var ended: Word? = null
    private var after = 0
    private var pending: List<Tap> = emptyList()
    // Whether a space came after it: until then "perro" may be the start of a password.
    private var spaced = false

    fun typed(key: Char, x: Float, y: Float, boxes: List<KeyBox>) {
        if (boxes.none { it.key == key }) return clear()
        ended = null
        pending = emptyList()
        deleting = false
        word.raw += Raw(key, x, y, boxes)
    }

    /** The space bar, or a low tap read as one, after [finished]: only how high it landed says anything. */
    fun space(dy: Float) {
        word.lead = Tap(TapZones.SPACE, 0f, dy)
    }

    /**
     * The next letter starts a word, so the last one stays as it is: returns
     * what it teaches. Letters still here belong to one that ended without [finished].
     */
    fun startWord(): List<Tap> {
        if (word.raw.isNotEmpty()) word = Word()
        return settle()
    }

    /** What the last finished word teaches, handed over once. */
    fun settle(): List<Tap> = (if (spaced) pending else emptyList()).also {
        pending = emptyList()
        ended = null
        spaced = false
    }

    /**
     * [char], the one before the cursor, is about to be deleted. If it is not
     * the one expected, the cursor moved or the app changed the text, and
     * nothing here can be trusted.
     */
    fun deleted(char: Char?) {
        val last = word.raw.lastOrNull()
        when {
            char == null -> clear()
            last != null && last.key == char.lowercaseChar() -> {
                if (!deleting) word.drafts += word.raw.toList()
                deleting = true
                // Not removeLast(): compiled against SDK 35 that is a method older Androids lack.
                word.raw.removeAt(word.raw.lastIndex)
            }
            last == null && !char.isLetter() && after > 0 && ended != null -> {
                word.lead = null
                spaced = false
                if (--after == 0) {
                    word = ended!!
                    ended = null
                    pending = emptyList()
                }
            }
            else -> clear()
        }
    }

    /** [next], no letter, is about to be typed after [before]. */
    fun finished(before: String, next: Char, knows: (String) -> Boolean) {
        val done = word
        deleting = false
        if (done.raw.isEmpty()) {
            word = Word()
            if (ended != null) after++
            follow(next)
            return
        }
        val typed = done.text()
        if (typed != currentWord(before).lowercase()) return clear()
        end(done, if (isProse(before) && knows(typed)) listOfNotNull(done.lead) + done.raw.mapNotNull { it.on(it.key) } + corrections(done.drafts, typed) else emptyList())
        follow(next)
    }

    private fun follow(next: Char) {
        if (next.isWhitespace()) spaced = true
        else if (next !in CLOSING) pending = emptyList()
    }

    /**
     * Whether the word at the end of [before] stands on its own, as in a
     * sentence. Digits and symbols cut a password into pieces, and many short
     * pieces are words: "xK9#mP" must not count as "mp".
     */
    private fun isProse(before: String): Boolean {
        val word = currentWord(before)
        val previous = before.dropLast(word.length).lastOrNull()
        return word.length >= MIN_LETTERS && (previous == null || previous.isWhitespace() || previous in OPENING)
    }

    /** The strip puts [by] and a space in the place of the word that ends [before]: the letters of [by] were not tapped, but the wrong ones were. */
    fun replaced(before: String, by: String, knows: (String) -> Boolean) {
        val done = word
        if (done.raw.isEmpty() || done.text() != currentWord(before).lowercase() || !isProse(before) || !knows(by.lowercase())) return clear()
        end(Word(), corrections(done.drafts + listOf(done.raw.toList()), by.lowercase()))
        spaced = true
    }

    private fun end(done: Word, teaches: List<Tap>) {
        ended = done
        after = 1
        pending = teaches
        spaced = false
        word = Word()
        deleting = false
    }

    fun clear() {
        word = Word()
        ended = null
        pending = emptyList()
        after = 0
        spaced = false
        deleting = false
    }

    /**
     * The taps of [drafts] that [final] puts on the key beside the one they
     * typed. A draft counts only if it is the same word badly tapped: at most
     * [MAX_EDITS] letters apart, fewer in a short word, and every changed
     * letter a neighbour of the right one. Anything else is a change of mind.
     * And a tap in the middle of its key hit what it was aimed at: v for b
     * there is spelling, not a slip.
     */
    private fun corrections(drafts: List<List<Raw>>, final: String): List<Tap> {
        val misses = LinkedHashMap<Raw, Tap>() // a slip that is in two drafts is still one tap
        for (draft in drafts) {
            val boxes = draft.firstOrNull()?.boxes ?: continue
            // The key that types each letter: ó is on o, ñ has its own where it is drawn.
            val keys = final.map { c -> if (boxes.any { it.key == c }) c else unaccented(c) }
            val changes = changed(draft, keys) ?: continue
            fun box(key: Char) = boxes.firstOrNull { it.key == key }
            // A letter typed on another layout (🌐) has no key among these.
            if (changes.any { (raw, key) -> box(raw.key)?.let { box(key)?.nextTo(it) } != true }) continue
            for ((raw, key) in changes) if (!raw.centred()) misses[raw] = raw.on(key, insteadOf = raw.key)!!
        }
        return misses.values.toList()
    }

    /**
     * The letters of [draft] that [final] has as another, or null if they are
     * not the same word. Levenshtein's distance, against as much of [final]
     * as the draft had reached: what comes after was not typed yet.
     */
    private fun changed(draft: List<Raw>, final: List<Char>): List<Pair<Raw, Char>>? {
        val d = Array(draft.size + 1) { i -> IntArray(final.size + 1) { j -> if (i == 0) j else i } }
        for (i in 1..draft.size) for (j in 1..final.size) {
            val swap = d[i - 1][j - 1] + if (draft[i - 1].key == final[j - 1]) 0 else 1
            d[i][j] = minOf(swap, d[i - 1][j] + 1, d[i][j - 1] + 1)
        }
        var i = draft.size
        // Of the ends as close as each other, the one with as many letters.
        var j = final.indices.map { it + 1 }.minWithOrNull(compareBy({ d[i][it] }, { abs(it - i) })) ?: return null
        if (d[i][j] > minOf(MAX_EDITS, final.size / 2)) return null
        val out = ArrayList<Pair<Raw, Char>>()
        while (i > 0 && j > 0) {
            val same = draft[i - 1].key == final[j - 1]
            when {
                d[i][j] == d[i - 1][j - 1] + (if (same) 0 else 1) -> {
                    if (!same) out += draft[i - 1] to final[j - 1]
                    i--; j--
                }
                d[i][j] == d[i - 1][j] + 1 -> i--
                else -> j--
            }
        }
        return out.asReversed()
    }

    private fun unaccented(c: Char): Char = Normalizer.normalize(c.toString(), Normalizer.Form.NFD).first()

    private fun KeyBox.nextTo(o: KeyBox): Boolean =
        abs((left + width / 2) - (o.left + o.width / 2)) < 1.6f * width && abs(top - o.top) < 1.1f * height

    private companion object {
        const val MAX_EDITS = 2
        /** The dictionaries have hundreds of two-letter words, and any password some of them. */
        const val MIN_LETTERS = 3
        const val OPENING = "¿¡(\"'«“"
        const val CLOSING = ",.;:?!)\"'»”…"
    }
}
