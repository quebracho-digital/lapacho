package digital.quebracho.lapacho.ime

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TapGuessTest {
    private val space = TapGuess(word = "block", landed = 'c', typed = " ")

    @Test fun deletingTheGuessMakesTheSameTapLiteral() {
        assertFalse(space.refuses("block", 'c'))
        space.onDelete("the block ")
        assertTrue(space.refuses("block", 'c'))
        assertFalse(space.refuses("block", 'v'))
        assertFalse(space.refuses("blocks", 'c'))

        val neighbour = TapGuess("c", 'p', "o")
        neighbour.onDelete("c")
        assertFalse(neighbour.refuses("c", 'p'))
        neighbour.onDelete("Co")
        assertTrue(neighbour.refuses("C", 'p'))
    }

    @Test fun deletingSomethingElseDoesNot() {
        space.onDelete("the block h")
        assertFalse(space.refuses("block", 'c'))
    }

    /** With the lists in the app, a low c after "block" is a letter; after a word nothing continues, a space. */
    @Test fun aLowCAfterBlockIsTheLetter() {
        val words = listOf("es", "en").flatMap { File("src/main/assets/dict/$it.txt").readLines() }
            .filter { !it.startsWith("#") }.map { it.substringBefore(' ') }.toSet()
        fun low(word: String) = LapachoIme.meantKey(
            word, 'c', 0.5f, 0.99f, 'x', 'v', true, isPrefix = { p -> words.any { it.startsWith(p) } }, knows = { it in words },
        )
        assertEquals('c', low("block"))
        assertEquals(' ', low("blocks"))
    }
}
