package digital.quebracho.lapacho.ime

import android.text.InputType
import kotlin.math.ln

/**
 * How common each letter is in the languages on screen, as a push on the
 * border between two keys: a tap in the doubtful strip goes to the commoner
 * letter. Never more than [STRIP] of a key, so the rest of the key, its centre
 * first, is untouched, and never against a rare letter, see [FLOOR]. The tables come from `tools/letter_freq.py`.
 */
class LetterPrior(private val share: Map<Char, Float>) {
    /** How far the border after [a] and before [b] moves towards [b], in keys. */
    fun border(a: Char, b: Char): Float {
        val pa = share[a] ?: return 0f
        val pb = share[b] ?: return 0f
        if (minOf(pa, pb) < FLOOR) return 0f
        return (VARIANCE * ln(pa / pb)).coerceIn(-STRIP, STRIP)
    }

    companion object {
        /** Taps scattered around a key by 0.2 of a key: the border where both letters are as likely. */
        private const val VARIANCE = 0.04f
        /** The most the border moves, in keys: everything past it is the drawn key's. */
        const val STRIP = 0.12f
        /**
         * Letters under this share, in percent, neither gain nor lose ground:
         * without it w, k, q and j were missed up to two and a half times as often.
         */
        private const val FLOOR = 1f

        /** Whether a field holds prose: an address is not spelled like a language. */
        fun fits(inputType: Int): Boolean {
            if (inputType and InputType.TYPE_MASK_CLASS != InputType.TYPE_CLASS_TEXT) return false
            return inputType and InputType.TYPE_MASK_VARIATION !in setOf(
                InputType.TYPE_TEXT_VARIATION_URI,
                InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS,
            )
        }

        /** The tables of the languages in use, averaged; null when none has one. */
        fun of(tables: List<String>): LetterPrior? {
            val parsed = tables.map(::parse).filter { it.isNotEmpty() }
            if (parsed.isEmpty()) return null
            val letters = parsed.flatMap { it.keys }.toSet()
            return LetterPrior(letters.associateWith { c -> parsed.sumOf { (it[c] ?: MISSING).toDouble() }.toFloat() / parsed.size })
        }

        /** A letter a language does not have still gets typed in it now and then. */
        private const val MISSING = 0.01f

        private fun parse(table: String): Map<Char, Float> = table.lines().filter { !it.startsWith("#") }.mapNotNull { line ->
            val (k, v) = line.split(' ').takeIf { it.size == 2 } ?: return@mapNotNull null
            val c = k.singleOrNull() ?: return@mapNotNull null
            v.toFloatOrNull()?.takeIf { it > 0 }?.let { c to it }
        }.toMap()
    }
}
