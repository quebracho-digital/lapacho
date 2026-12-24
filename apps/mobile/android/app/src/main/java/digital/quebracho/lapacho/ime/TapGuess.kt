package digital.quebracho.lapacho.ime

import digital.quebracho.lapacho.currentWord

/**
 * The last tap [LapachoIme.meantKey] read as another key: after [word] the
 * finger landed on [landed], which would have typed [literal], and the
 * keyboard typed [typed] instead. Kept, in memory only, so the guess can be
 * taken back: the dictionary has no "blockchain", so a low c after "block"
 * looks exactly like a space until the rest of the word is there.
 */
class TapGuess(private val word: String, private val landed: Char, private val typed: String, private val literal: String) {
    private var refused = false

    /** A character is about to be deleted after [before]: if it is this guess, the guess was wrong. */
    fun onDelete(before: String) {
        if (typed.isNotEmpty() && before.endsWith(typed, ignoreCase = true) &&
            currentWord(before.dropLast(typed.length)).equals(word, ignoreCase = true)
        ) {
            refused = true
        }
    }

    /** Whether a tap on [key] after [word] is this one again, which the user already took back. */
    fun refuses(word: String, key: Char): Boolean =
        refused && key == landed && word.equals(this.word, ignoreCase = true)

    /**
     * Whether this guess is settled once a character that is no letter is typed
     * after [before]: it was deleted, or the word after it is over. Kept any
     * longer, it could take back a space the user typed later.
     */
    fun isOver(before: String): Boolean {
        val since = currentWord(before)
        val beforeSince = before.dropLast(since.length)
        return refused || typed != " " || since.isEmpty() || beforeSince.endsWith(" ") &&
            currentWord(beforeSince.dropLast(1)).equals(word, ignoreCase = true)
    }

    /**
     * What to put in place of the guessed space and the letters typed since,
     * if those only make sense with the letter the finger was on: "block hain"
     * gives "chain". Null while the space can still be right. [finished] says
     * the word is over: until then a prefix is enough to wait ("haines").
     */
    fun joined(before: String, finished: Boolean, isPrefix: (String) -> Boolean, knows: (String) -> Boolean): String? {
        val since = currentWord(before)
        // Deleted once: a space here now is the user's own.
        if (refused || typed != " " || since.isEmpty() || !before.endsWith(" $since")) return null
        if (!currentWord(before.dropLast(since.length + 1)).equals(word, ignoreCase = true)) return null
        val alone = since.lowercase()
        val whole = (literal + since).lowercase()
        val letterMeant = if (finished) !knows(alone) && knows(whole) else !isPrefix(alone) && isPrefix(whole)
        return if (letterMeant) literal + since else null
    }
}
