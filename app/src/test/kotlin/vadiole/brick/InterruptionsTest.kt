package vadiole.brick

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import vadiole.brick.session.Exit
import vadiole.brick.session.Interruption
import vadiole.brick.session.Interruptions

class InterruptionsTest {
    private val minute = 60_000L
    private val id = 5_000_000_000L
    private val t = 1_000_000_000L
    private val lock = Interruptions.summary(id)

    private fun find(vararg exits: Exit, seen: Long = 0, end: Long = t + 60 * minute, restart: Long = t + 3 * minute, stopped: Boolean = false) =
        Interruptions.find(exits.toList(), seen, id, end, restart, stopped)

    @Test
    fun `a kill during the lock is a gap until the restart`() {
        assertEquals(Interruption(t, 3 * minute, false), find(Exit(t, lock)))
    }

    @Test
    fun `a sticky restart within a minute is not worth a line`() {
        assertNull(find(Exit(t, lock), restart = t + 2_000))
    }

    @Test
    fun `exits outside this lock are ignored`() {
        assertNull(find(Exit(t, null)))
        assertNull(find(Exit(t, Interruptions.summary(id + 1))))
    }

    @Test
    fun `exits already seen are ignored`() {
        assertNull(find(Exit(t, lock), seen = t))
    }

    @Test
    fun `the gap stops at the end of the lock`() {
        assertEquals(Interruption(t, 2 * minute, false), find(Exit(t, lock), end = t + 2 * minute, restart = t + 9 * minute))
    }

    @Test
    fun `the newest exit decides`() {
        assertEquals(Interruption(t + minute, 2 * minute, false), find(Exit(t, lock), Exit(t + minute, lock)))
    }

    @Test
    fun `a force stop is always reported`() {
        assertEquals(Interruption(t, 1_000, true), find(Exit(t, lock), restart = t + 1_000, stopped = true))
    }

    @Test
    fun `records survive encoding`() {
        val list = listOf(Interruption(t, 3 * minute, false), Interruption(t + 9 * minute, 0, true))
        assertEquals(list, Interruptions.decode(Interruptions.encode(list)))
        assertEquals(emptyList<Interruption>(), Interruptions.decode(null))
        assertEquals(emptyList<Interruption>(), Interruptions.decode(""))
    }
}
