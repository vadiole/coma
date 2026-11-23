package vadiole.brick

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import vadiole.brick.session.CrashGuard

class CrashGuardTest {
    private val minute = 60_000L

    @Test
    fun `three crashes within ten minutes trip the guard`() {
        var times = emptyList<Long>()
        times = CrashGuard.record(times, 0)
        times = CrashGuard.record(times, 4 * minute)
        assertFalse(CrashGuard.tripped(times, 4 * minute))
        times = CrashGuard.record(times, 9 * minute)
        assertTrue(CrashGuard.tripped(times, 9 * minute))
    }

    @Test
    fun `crashes older than ten minutes are forgotten`() {
        var times = emptyList<Long>()
        times = CrashGuard.record(times, 0)
        times = CrashGuard.record(times, 5 * minute)
        times = CrashGuard.record(times, 10 * minute)
        assertFalse(CrashGuard.tripped(times, 10 * minute))
        assertEquals(listOf(5 * minute, 10 * minute), CrashGuard.recent(times, 10 * minute))
    }

    @Test
    fun `the record keeps no more than the limit`() {
        var times = emptyList<Long>()
        repeat(10) { times = CrashGuard.record(times, it * 1000L) }
        assertEquals(CrashGuard.LIMIT, times.size)
    }

    @Test
    fun `crashes stamped after now still count, failing open`() {
        var times = emptyList<Long>()
        times = CrashGuard.record(times, 20 * minute)
        times = CrashGuard.record(times, 21 * minute)
        times = CrashGuard.record(times, 2 * minute)
        assertTrue(CrashGuard.tripped(times, 2 * minute))
    }
}
