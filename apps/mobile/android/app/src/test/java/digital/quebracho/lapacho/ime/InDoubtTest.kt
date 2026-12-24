package digital.quebracho.lapacho.ime

import org.junit.Assert.assertEquals
import org.junit.Test

/** Which keys light up when a tap in a password is refused. Keys of 100 x 100, so the strip is 3 wide. */
class InDoubtTest {
    // Two rows that line up, and a third half a key to the right with a wide key at each end.
    private val keys = "qwe".mapIndexed { i, c -> KeyBox(c, 100f * i, 0f, 100f, 90f, above = 10f) } +
        "asd".mapIndexed { i, c -> KeyBox(c, 100f * i, 90f, 100f, 100f) } +
        KeyBox('<', 0f, 190f, 50f, 100f) + KeyBox('z', 50f, 190f, 100f, 100f) + KeyBox('>', 150f, 190f, 150f, 100f)

    private fun lit(x: Float, y: Float, on: Char) =
        LapachoIme.inDoubt(x, y, keys.first { it.key == on }, keys).map { keys[it].key }.joinToString("")

    @Test fun onASideTheTwoKeysThatShareIt() {
        assertEquals("as", lit(99f, 140f, 'a'))
        assertEquals("as", lit(101f, 140f, 's'))
        assertEquals("sz", lit(120f, 189f, 's'))
        assertEquals("ws", lit(150f, 91f, 's'))
    }

    @Test fun atACornerAllThatMeetThere() {
        assertEquals("qwas", lit(99f, 91f, 'a'))
        assertEquals("a<z", lit(49f, 189f, 'a'))
        assertEquals("asz", lit(101f, 189f, 's'))
    }

    @Test fun atTheOuterEdgeOnlyKeysThatExist() {
        assertEquals("qa", lit(1f, 89f, 'q'))
        assertEquals("d>", lit(299f, 189f, 'd'))
        // In the gap over the top row, which is part of its keys.
        assertEquals("qw", lit(99f, -5f, 'q'))
    }
}
