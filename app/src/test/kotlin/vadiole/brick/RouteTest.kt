package vadiole.brick

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import vadiole.brick.session.EndReason
import vadiole.brick.session.Interruption
import vadiole.brick.session.LockPlan
import vadiole.brick.session.LockState
import vadiole.brick.session.Pause
import vadiole.brick.session.Pending
import vadiole.brick.session.Presets
import vadiole.brick.session.Route
import vadiole.brick.session.Session
import vadiole.brick.session.StartCard
import vadiole.brick.session.StartInfo
import vadiole.brick.session.Totals
import vadiole.brick.session.Gain
import vadiole.brick.session.UndoWindow
import java.time.LocalDateTime
import java.time.ZoneId

class RouteTest {
    private val minute = 60_000L
    private val hour = 60 * minute
    private val warsaw = ZoneId.of("Europe/Warsaw")
    private val utc = ZoneId.of("UTC")
    private val info = StartInfo(0L, 0, null, null, emptyList(), hour, Presets.default, strict = false, fullScreenTimer = false)
    private val locked = LockState.Locked(1L, hour, Pause.NoPauses)
    private val pending = Pending(LockPlan.For(hour), Presets.default, hour, 0L, 0L, 5_000L)

    private fun wall(text: String, zone: ZoneId = utc) = LocalDateTime.parse(text).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `a lock until a time ends at the next time of that day`() {
        val now = wall("2026-11-28T20:05:37")
        assertEquals(wall("2026-11-29T07:00:00") - now, LockPlan.Until(7 * 60).durationAt(now, utc))
        assertEquals(wall("2026-11-28T22:30:00") - now, LockPlan.Until(22 * 60 + 30).durationAt(now, utc))
        assertEquals(24 * hour, LockPlan.Until(20 * 60 + 5).durationAt(wall("2026-11-28T20:05:00"), utc))
        assertEquals(hour, LockPlan.For(hour).durationAt(now, utc))
    }

    @Test
    fun `a lock until a time follows the zone across a clock change and never runs past 24 hours`() {
        val now = wall("2026-10-24T22:00:00", warsaw)
        assertEquals(10 * hour, LockPlan.Until(7 * 60).durationAt(now, warsaw))
        val sameMinute = wall("2026-10-24T22:00:00", warsaw)
        assertEquals(Session.MAX_DURATION_MS, LockPlan.Until(22 * 60).durationAt(sameMinute, warsaw))
        val spring = wall("2026-03-28T22:00:00", warsaw)
        assertEquals(8 * hour, LockPlan.Until(7 * 60).durationAt(spring, warsaw))
    }

    @Test
    fun `plans survive storage and bad input is dropped`() {
        listOf(LockPlan.For(95 * minute), LockPlan.Until(0), LockPlan.Until(23 * 60 + 59)).forEach {
            assertEquals(it, LockPlan.decode(it.encode()))
        }
        listOf(null, "", "for", "for:0", "for:x", "until:1440", "until:-1", "at:5").forEach { assertNull(LockPlan.decode(it)) }
    }

    @Test
    fun `the undo window is 5 seconds, 10 for no pause or 8 hours and longer`() {
        val any = Presets.find("any")!!
        val none = Presets.find("none")!!
        assertEquals(5_000L, UndoWindow.windowMs(hour, any))
        assertEquals(10_000L, UndoWindow.windowMs(8 * hour, any))
        assertEquals(10_000L, UndoWindow.windowMs(hour, none))
        assertFalse(pending.isStale(15_000L))
        assertTrue(pending.isStale(15_001L))
        assertEquals(2_000L, pending.leftMs(3_000L))
        assertEquals(0L, pending.leftMs(9_000L))
    }

    @Test
    fun `a running lock always routes to the lock screen, the wait and the pause included`() {
        val states = listOf(
            locked,
            LockState.Reserved(1L, hour, minute, minute),
            LockState.Paused(1L, hour, 2L, minute),
            LockState.EndingEarly(1L, hour, 2L, minute),
        )
        states.forEach {
            val route = Route.of(it, pending, welcomed = false) { info }
            assertEquals(Route.Lock(it), route)
            assertTrue(route.showsLock)
        }
    }

    @Test
    fun `an end waits for done, an interrupted lock goes to start`() {
        val done = LockState.Finished(1L, EndReason.Time, keptMs = hour)
        val early = LockState.Finished(1L, EndReason.Early, keptMs = minute)
        assertEquals(Route.Ended(done), Route.of(done, null, welcomed = true) { info })
        assertEquals(Route.Ended(early), Route.of(early, pending, welcomed = true) { info })
        val stopped = LockState.Finished(1L, EndReason.Stopped)
        assertEquals(Route.Start(info), Route.of(stopped, null, welcomed = true) { info })
        assertFalse(Route.of(stopped, null, welcomed = true) { info }.showsLock)
    }

    @Test
    fun `undo, then welcome, then start`() {
        assertEquals(Route.Undo(pending), Route.of(LockState.Idle, pending, welcomed = false) { info })
        assertEquals(Route.Welcome, Route.of(LockState.Idle, null, welcomed = false) { info })
        assertEquals(Route.Start(info), Route.of(LockState.Idle, null, welcomed = true) { info })
    }

    @Test
    fun `start shows one card, the interrupted end first, then a stop, then the offer`() {
        val admin = LockState.Finished(1L, EndReason.Admin)
        val gap = listOf(Interruption(1L, 12 * minute, forceStopped = false))
        assertEquals(StartCard.Ended(admin), StartCard.pick(admin, gap, offerDue = true))
        assertEquals(StartCard.Stopped(gap), StartCard.pick(LockState.Finished(1L, EndReason.Time), gap, offerDue = true))
        assertEquals(StartCard.Offer(), StartCard.pick(null, emptyList(), offerDue = true))
        assertEquals(StartCard.Offer(again = true), StartCard.pick(null, emptyList(), offerDue = true, offerAgain = true))
        assertNull(StartCard.pick(null, emptyList(), offerDue = false))
    }

    @Test
    fun `the full-screen timer offer comes after the first lock until dismissed or turned on`() {
        assertFalse(StartCard.offerDue(lockCount = 0, offerDone = false, fullScreenTimer = false))
        assertTrue(StartCard.offerDue(lockCount = 1, offerDone = false, fullScreenTimer = false))
        assertFalse(StartCard.offerDue(lockCount = 1, offerDone = true, fullScreenTimer = false))
        assertFalse(StartCard.offerDue(lockCount = 3, offerDone = false, fullScreenTimer = true))
    }

    @Test
    fun `a dismissed offer comes back once, five locks after not now`() {
        assertFalse(StartCard.offerDue(lockCount = 2, offerDone = false, fullScreenTimer = false, dismissedAt = 2))
        assertFalse(StartCard.offerDue(lockCount = 6, offerDone = false, fullScreenTimer = false, dismissedAt = 2))
        assertTrue(StartCard.offerDue(lockCount = 7, offerDone = false, fullScreenTimer = false, dismissedAt = 2))
        assertFalse(StartCard.offerDue(lockCount = 12, offerDone = true, fullScreenTimer = false, dismissedAt = 2))
        assertFalse(StartCard.offerDue(lockCount = 7, offerDone = false, fullScreenTimer = true, dismissedAt = 2))
    }

    @Test
    fun `the total grows by the time kept and start counts up from the total it last showed`() {
        val first = Totals(0L, 0, null).credit(95 * minute)
        assertEquals(Totals(95 * minute, 1, Gain(0L, 95 * minute)), first)
        val unseen = first.credit(20 * minute)
        assertEquals(Gain(0L, 115 * minute), unseen.gain)
        assertEquals(115 * minute, unseen.totalMs)
        val seen = Totals(3 * hour, 4, null).credit(minute)
        assertEquals(Gain(3 * hour, minute), seen.gain)
        assertEquals(5, seen.lockCount)
        assertNull(Totals(hour, 1, null).credit(0L).gain)
    }
}
