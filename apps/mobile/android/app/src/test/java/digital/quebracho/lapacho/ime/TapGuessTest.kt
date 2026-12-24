package digital.quebracho.lapacho.ime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** "blockchain" with a low c: the keyboard read the c as a space after "block". */
class TapGuessTest {
    // "haines" is why "hain" alone does not give the guess away before the word ends.
    private val words = setOf("block", "chain", "haines", "hola", "bien", "buen", "como")
    private val isPrefix = { p: String -> words.any { it.startsWith(p) } }
    private val knows = { w: String -> w in words }
    private val space = TapGuess(word = "block", landed = 'c', typed = " ", literal = "c")

    private fun joined(guess: TapGuess, before: String, finished: Boolean) = guess.joined(before, finished, isPrefix, knows)

    @Test fun theLetterComesBackWhenTheNextWordOnlyMakesSenseWithIt() {
        assertNull(joined(space, "the block hain", finished = false))
        assertEquals("chain", joined(space, "the block hain", finished = true))
    }

    @Test fun itComesBackMidWordOnceNothingElseFits() {
        assertEquals("chai", TapGuess("block", 'c', " ", "c").joined("block hai", false, { it.startsWith("cha") }, knows))
    }

    @Test fun aSpaceThatWasRightStays() {
        val hola = TapGuess("hola", 'b', " ", "b")
        for (typed in listOf("b", "bi", "bie", "bien")) assertNull(joined(hola, "hola $typed", finished = false))
        assertNull(joined(hola, "hola bien", finished = true))
        // Unknown either way: a name is left as it was typed.
        assertNull(joined(hola, "hola xyz", finished = false))
        assertNull(joined(hola, "hola xyz", finished = true))
    }

    @Test fun textThatChangedMeanwhileIsNotTouched() {
        assertNull(joined(space, "something hain", finished = true))
        assertNull(joined(space, "block  hain", finished = true))
        assertNull(joined(space, "block ", finished = true))
        // A letter read as its neighbour is not a word break: nothing to join.
        assertNull(joined(TapGuess("c", 'p', "o", "p"), "co hain", finished = true))
    }

    @Test fun deletingTheGuessMakesTheSameTapLiteral() {
        assertFalse(space.refuses("block", 'c'))
        space.onDelete("the block ")
        assertTrue(space.refuses("block", 'c'))
        assertFalse(space.refuses("block", 'v'))
        assertFalse(space.refuses("blocks", 'c'))

        val neighbour = TapGuess("c", 'p', "o", "p")
        neighbour.onDelete("c")
        assertFalse(neighbour.refuses("c", 'p'))
        neighbour.onDelete("Co")
        assertTrue(neighbour.refuses("C", 'p'))
    }

    @Test fun deletingSomethingElseDoesNot() {
        space.onDelete("the block h")
        assertFalse(space.refuses("block", 'c'))
    }

    /** The guess was deleted and the user pressed the space bar: that space is theirs. */
    @Test fun aSpaceTypedAfterDeletingTheGuessStays() {
        space.onDelete("the block ")
        assertNull(joined(space, "the block hain", finished = true))
        assertTrue(space.isOver("the block"))
    }

    /** Settled with the word after it, so it cannot touch the same words later on. */
    @Test fun aGuessIsOverWhenTheWordAfterItEnds() {
        assertFalse(space.isOver("the block")) // just made: its own space is being typed
        assertTrue(space.isOver("the block xyz"))
        assertTrue(space.isOver("the block "))
        assertTrue(TapGuess("c", 'p', "o", "p").isOver("co"))
    }
}
