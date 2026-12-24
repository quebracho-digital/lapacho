package digital.quebracho.lapacho

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * No typed text and no clipboard content may reach logcat. Every value a log
 * call writes has to be on [ALLOWED]: counts, lengths, timings, the keyed hash
 * of a clip. A new one fails here until someone has looked at what it holds.
 */
class LogPrivacyTest {
    @Test fun logsOnlyWriteReviewedValues() {
        // Unit tests run in the module's directory, app/.
        val files = listOf("app", "plugin-terms", "plugin-voice")
            .flatMap { File("../$it/src/main/java").walk().filter { f -> f.extension == "kt" } }
        val calls = files.flatMap { f ->
            f.readLines().filter { CALL.containsMatchIn(it) }.map { f.name to it.trim() }
        }
        assertTrue("found no log calls: is the path right?", calls.isNotEmpty())

        val leaks = calls.flatMap { (file, line) -> values(line).filter { it !in ALLOWED }.map { "$file: $it" } }
        assertEquals("values logged without review", emptyList<String>(), leaks)
    }

    /** What a call writes besides fixed text; the whole line if it is not a one-line `Log.x(TAG, "…")`. */
    private fun values(line: String): List<String> {
        val (text, rest) = ONE_LINE.find(line)?.destructured ?: return listOf(line)
        return VALUE.findAll(text).map { it.groupValues[1] + it.groupValues[2] }.toList() +
            listOf(rest).filter { it.isNotEmpty() }
    }

    private companion object {
        val CALL = Regex("""\bLog\.\w+\(|\bprintln\(|printStackTrace\(""")
        val ONE_LINE = Regex("""^Log\.\w+\(TAG, "([^"]*)"(.*)\)$""")
        val VALUE = Regex("""\$\{([^}]*)\}|\$(\w+)""")
        val ALLOWED = setOf(
            ", e",
            "it.size()", "clips.size", "hits.size", "fixes.size", "words.size", "points.size / 2",
            "raw.length", "word.length", "TOP_N", "coldStartMs",
            "(System.nanoTime() - t0) / 1000", "(System.nanoTime() - t0) / 1_000_000",
            "id.take(8)", // blake3 keyed with a secret: says nothing about the clip
            ".format(audio.size / (RATE * 2.0), peak(audio))",
        )
    }
}
