package digital.quebracho.lapacho.ime

import digital.quebracho.lapacho.currentWord

/**
 * The last tap [LapachoIme.meantKey] read as another key: after [word] the
 * finger landed on [landed] and the keyboard typed [typed] instead. Kept, in
 * memory only, so that deleting it settles it: the same tap again is the key
 * that was touched. Nothing already typed is ever changed on its account.
 */
class TapGuess(private val word: String, private val landed: Char, private val typed: String) {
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
}
