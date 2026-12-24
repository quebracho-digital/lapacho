package digital.quebracho.lapacho

import digital.quebracho.lapacho.ime.TapZones
import java.io.File
import java.io.RandomAccessFile

/** How long the learning mode stays on by itself. */
const val LEARN_FOR_MS = 7 * 24 * 60 * 60 * 1000L

/** The learning mode's switch ([until] 0: off) and what it learned. */
class TapLearning(val until: Long = 0, val paused: Boolean = false, val zones: TapZones = TapZones()) {
    /** Also off if the clock was set back to before it was turned on: a week is a week. */
    fun isOn(now: Long): Boolean = !paused && isRunning(now)

    /** Whether a tap may be counted at all. Never in a private field. */
    fun learnsIn(privateField: Boolean, now: Long): Boolean = !privateField && isOn(now)

    /** On, or paused with days left. */
    fun isRunning(now: Long): Boolean = now < until && now >= until - LEARN_FOR_MS
}

/**
 * The learning mode's one file: the switch, then [TapZones]'s numbers. Plain
 * text in the app's private storage, so deleting it deletes everything; a
 * database would keep old pages around. It has no date but the one the mode
 * ends on.
 */
class TapStore(private val dir: File) {
    private val file = File(dir, "tap-zones")

    fun load(): TapLearning = locked {
        val text = runCatching { file.readText() }.getOrNull() ?: return@locked TapLearning()
        val lines = text.lines()
        if (lines.firstOrNull() != MAGIC) return@locked TapLearning()
        fun field(name: String) = lines.firstOrNull { it.startsWith("$name ") }?.substringAfter(' ')?.toLongOrNull() ?: 0
        TapLearning(field("until"), field("paused") == 1L, TapZones.read(text))
    }

    /** Turns the mode on for [LEARN_FOR_MS]. Only from the confirmation in the app. */
    fun start(now: Long) = locked { save(TapLearning(now + LEARN_FOR_MS, false, load().zones)) }

    fun pause(paused: Boolean) = locked { load().let { save(TapLearning(it.until, paused, it.zones)) } }

    /** The numbers and the switch: the mode is off after this. */
    fun deleteAll() = locked {
        file.delete()
        File(dir, TMP).delete()
        Unit
    }

    /**
     * Adds what the keyboard [learned] while the mode that ends at [session]
     * was on. False, and nothing written, if that mode was deleted or
     * replaced since: deleted numbers must not come back.
     */
    fun merge(session: Long, learned: TapZones): Boolean = locked {
        val now = load()
        if (session == 0L || now.until != session) return@locked false
        now.zones.add(learned)
        save(now)
        true
    }

    private fun save(l: TapLearning) {
        val tmp = File(dir, TMP)
        tmp.writeText("$MAGIC\nuntil ${l.until}\npaused ${if (l.paused) 1 else 0}\n${l.zones.write()}")
        check(tmp.renameTo(file)) { "could not save the tap zones" }
    }

    /**
     * The keyboard and the app are two processes: without the file lock, a
     * keyboard halfway through [merge] could write back what the app just
     * deleted. The lock file is always empty.
     */
    private fun <T> locked(block: () -> T): T = synchronized(LOCK) {
        if (held) return block()
        RandomAccessFile(File(dir, "tap-zones.lock"), "rw").channel.use { channel ->
            channel.lock().use {
                held = true
                try { block() } finally { held = false }
            }
        }
    }

    private companion object {
        val LOCK = Any()
        /** Whether this process is already inside [locked]: a file lock is not reentrant. */
        var held = false
        const val MAGIC = "#lapacho-taps 1"
        const val TMP = "tap-zones.tmp"
    }
}
