package digital.quebracho.lapacho.ime

import digital.quebracho.lapacho.ime.LapachoIme.Companion.meantKey
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sqrt

/**
 * A letter key on screen, in pixels of the rows that hold it. [above] is the
 * gap over the top row, not drawn, whose taps are the key's too.
 */
class KeyBox(val key: Char, val left: Float, val top: Float, val width: Float, val height: Float, private val above: Float = 0f) {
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
     * How far off centre [key]'s taps land. Zero until there are [MIN_TAPS];
     * then it grows into the mean, so a border never jumps. A miss counts
     * [MISS_WEIGHT] times: it says where the border is, a clean tap only that
     * the key is around there.
     */
    private fun offset(profile: String, key: Char): Pair<Float, Float> {
        val name = name(key)
        var all = keys["$profile $name"] ?: return 0f to 0f
        if (all.n < MIN_TAPS) return 0f to 0f
        for ((k, o) in misses) if (k.startsWith("$profile ") && k.endsWith(" $name")) {
            repeat(MISS_WEIGHT - 1) { all += o }
        }
        val trust = all.n / (all.n + MIN_TAPS.toFloat())
        return all.meanX() * trust to all.meanY() * trust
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
    ): Char {
        if (abs(landed.dx(x)) <= CENTRE && abs(landed.dy(y)) <= CENTRE) return landed.key
        val off = HashMap<Char, Pair<Float, Float>>()
        fun offsetOf(key: Char) = off.getOrPut(key) { offset(profile, key) }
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
            l?.key, r?.key, spaceBelow, isPrefix, knows,
        )
    }

    companion object {
        /** Below this many taps a key is where it is drawn. */
        const val MIN_TAPS = 30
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
 * The taps of the word being typed, in memory only. They become numbers in
 * [TapZones] when the word ends and turns out to be one the keyboard knows,
 * typed key by key; anything else is dropped.
 */
class TapWord {
    private class Raw(val key: Char, val x: Float, val y: Float)

    private val taps = ArrayList<Tap>()
    private val raw = ArrayList<Raw>()
    private val misses = ArrayList<Tap>()
    // The farthest letter just deleted: what the next one stands in for.
    private var undone: Raw? = null

    fun typed(key: Char, x: Float, y: Float, boxes: List<KeyBox>) {
        val box = boxes.firstOrNull { it.key == key } ?: return clear()
        val wrong = undone
        undone = null
        if (wrong != null && wrong.key != key && boxes.firstOrNull { it.key == wrong.key }?.nextTo(box) == true) {
            // Before the tap that replaced it, and not one of the word's letters.
            misses += Tap(key, box.dx(wrong.x), box.dy(wrong.y), insteadOf = wrong.key)
        }
        taps += Tap(key, box.dx(x), box.dy(y))
        raw += Raw(key, x, y)
    }

    /** The space bar, or a low tap read as one: only how high it landed says anything. */
    fun space(dy: Float) {
        clear()
        taps += Tap(TapZones.SPACE, 0f, dy)
        raw += Raw(TapZones.SPACE, 0f, 0f)
    }

    /** The next letter starts a word: letters still here belong to one that ended without [finished]. */
    fun startWord() {
        if (taps.any { it.key != TapZones.SPACE }) clear()
    }

    fun deleted() {
        undone = raw.removeLastOrNull()?.takeIf { it.key != TapZones.SPACE }
        taps.removeLastOrNull()
    }

    fun finished(word: String, knows: (String) -> Boolean): List<Tap> {
        val typed = taps.filter { it.key != TapZones.SPACE }.joinToString("") { it.key.toString() }
        val ok = typed.isNotEmpty() && typed == word.lowercase() && knows(typed)
        val learned = if (ok) taps + misses else emptyList()
        clear()
        return learned
    }

    fun clear() {
        taps.clear()
        raw.clear()
        misses.clear()
        undone = null
    }

    private fun KeyBox.nextTo(o: KeyBox): Boolean =
        abs((left + width / 2) - (o.left + o.width / 2)) < 1.6f * width && abs(top - o.top) < 1.1f * height
}
