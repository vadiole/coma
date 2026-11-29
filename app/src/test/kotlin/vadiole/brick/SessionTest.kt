package vadiole.brick

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import vadiole.brick.session.Clock
import vadiole.brick.session.EndEarly
import vadiole.brick.session.EndKind
import vadiole.brick.session.EndReason
import vadiole.brick.session.Enforcement
import vadiole.brick.session.LockState
import vadiole.brick.session.Pause
import vadiole.brick.session.PresetRules
import vadiole.brick.session.Presets
import vadiole.brick.session.Resolved
import vadiole.brick.session.Session

class SessionTest {
    private val second = 1_000L
    private val minute = 60_000L
    private val hour = 60 * minute
    private val minDuration = 5 * minute
    private val start = Clock(wall = 1_000_000_000L, elapsed = 50_000L, bootCount = 7)
    private val open = PresetRules(5 * minute)
    private val hourly = PresetRules(minute, windowMs = hour)
    private val three = PresetRules(3 * minute, cap = 3)
    private val threeTimes = PresetRules(minute, cap = 3)
    private val hourlyLevel = PresetRules(minute, windowMs = hour, floor = 3)
    private val sealed = PresetRules(0, cap = 0)
    private val wait = 5 * minute

    private fun Clock.plus(ms: Long, wallShift: Long = 0) = Clock(wall + ms + wallShift, elapsed + ms, bootCount)

    private fun rebooted(wall: Long, elapsed: Long = 5_000L) = Clock(wall, elapsed, start.bootCount + 1)

    private fun session(durationMs: Long) = Session.start(start, durationMs, "x", minDuration)!!

    private fun Session.at(now: Clock, rules: PresetRules): Resolved = resolve(now, rules)!!

    private fun Session.stateAt(now: Clock, rules: PresetRules) = at(now, rules).state

    private fun Session.reserveAt(now: Clock, rules: PresetRules) = at(now, rules).reserve()!!

    private fun Session.beginAt(now: Clock, rules: PresetRules) = at(now, rules).begin()!!

    private fun Session.pauseAt(now: Clock, rules: PresetRules) = reserveAt(now, rules).beginAt(now, rules)

    private fun Session.endAt(now: Clock, rules: PresetRules = open) = resolve(now, rules, wait)!!.requestEnd()!!

    @Test
    fun `durations run from the minimum to 24 hours for every preset`() {
        assertNull(Session.start(start, minDuration - 1, "open", minDuration))
        assertNotNull(Session.start(start, minDuration, "open", minDuration))
        assertNotNull(Session.start(start, 24 * hour, "sealed", minDuration))
        assertNull(Session.start(start, 24 * hour + 1, "sealed", minDuration))
        assertNull(Session.start(start, 24 * hour + 1, "open", minDuration))
    }

    @Test
    fun `the hold is the same 3 seconds and never longer than 5`() {
        assertEquals(3 * second, Presets.HOLD_MS)
        assertTrue(Presets.HOLD_MS <= 5 * second)
    }

    @Test
    fun `same boot follows elapsed time and ignores wall clock changes`() {
        val s = session(hour)
        val back = s.at(start.plus(10 * minute, wallShift = -5 * hour), open)
        assertEquals(50 * minute, back.left)
        assertEquals(start.wall - 5 * hour + hour, back.session.endWall)
        val forward = s.at(start.plus(10 * minute, wallShift = 30 * hour), open)
        assertEquals(50 * minute, forward.left)
    }

    @Test
    fun `the stored wall clock end is rewritten from the elapsed one`() {
        val shifted = start.plus(10 * minute, wallShift = 2 * hour)
        val checkpoint = session(hour).at(shifted, open).session
        assertEquals(shifted.wall + 50 * minute, checkpoint.endWall)
        assertEquals(start.elapsed + hour, checkpoint.endElapsed)
        assertEquals(50 * minute, checkpoint.remaining)
    }

    @Test
    fun `ends exactly at the end`() {
        val s = session(hour)
        assertEquals(1L, s.at(start.plus(hour - 1), open).left)
        assertNull(s.resolve(start.plus(hour), open))
        assertEquals(start.wall + hour, s.endsAt(start.plus(hour + 7 * minute)))
    }

    @Test
    fun `after a reboot the wall clock decides`() {
        val checkpoint = session(hour).at(start.plus(20 * minute), open).session
        assertEquals(30 * minute, checkpoint.at(rebooted(start.wall + 30 * minute), open).left)
    }

    @Test
    fun `after a reboot the time left is never longer than at the last checkpoint`() {
        val checkpoint = session(hour).at(start.plus(20 * minute), open).session
        assertEquals(40 * minute, checkpoint.at(rebooted(start.wall - 10 * hour), open).left)
        assertEquals(40 * minute, checkpoint.at(rebooted(start.wall + 20 * minute), open).left)
        assertEquals(40 * minute - 1, checkpoint.at(rebooted(start.wall + 20 * minute + 1), open).left)
    }

    @Test
    fun `after a reboot a clock set forward can end the lock early`() {
        val checkpoint = session(hour).at(start.plus(20 * minute), open).session
        assertEquals(1L, checkpoint.at(rebooted(start.wall + hour - 1), open).left)
        assertNull(checkpoint.resolve(rebooted(start.wall + hour), open))
        assertNull(checkpoint.resolve(rebooted(start.wall + 2 * hour), open))
    }

    @Test
    fun `a rebased session follows the elapsed time of the new boot`() {
        val checkpoint = session(hour).at(start.plus(20 * minute), open).session
        val boot = rebooted(start.wall + 30 * minute)
        val rebased = checkpoint.at(boot, open).session
        assertEquals(boot.bootCount, rebased.bootCount)
        assertEquals(20 * minute, rebased.at(boot.plus(10 * minute, wallShift = 3 * hour), open).left)
    }

    @Test
    fun `an unknown boot count falls back to the clamped wall clock`() {
        val unknown = Clock(start.wall, start.elapsed, -1)
        val s = Session.start(unknown, hour, "x", minDuration)!!
        val later = Clock(start.wall + 10 * minute, 1L, -1)
        assertEquals(50 * minute, s.at(later, open).left)
        val tampered = Clock(start.wall - 3 * hour, 1L, -1)
        assertEquals(hour, s.at(tampered, open).left)
    }

    @Test
    fun `a pause reserved by the hold starts its clock at the unlock`() {
        val s = session(hour)
        val reserved = s.reserveAt(start.plus(10 * minute), open)
        val waiting = reserved.stateAt(start.plus(10 * minute + 20 * second), open) as LockState.Reserved
        assertEquals(5 * minute, waiting.pauseMs)
        assertEquals(40 * second, waiting.lapsesInMs)
        val paused = reserved.beginAt(start.plus(10 * minute + 20 * second), open)
        val during = paused.stateAt(start.plus(15 * minute + 19 * second), open) as LockState.Paused
        assertEquals(second, during.pauseLeftMs)
        assertEquals(start.wall + 15 * minute + 20 * second, during.pauseEndAt)
        assertTrue(paused.stateAt(start.plus(15 * minute + 20 * second), open) is LockState.Locked)
    }

    @Test
    fun `a reservation nobody unlocks within 60 seconds lapses and the pause is returned`() {
        val reserved = session(hour).reserveAt(start.plus(10 * minute), three)
        assertTrue(reserved.stateAt(start.plus(11 * minute - 1), three) is LockState.Reserved)
        val lapsed = reserved.stateAt(start.plus(11 * minute), three) as LockState.Locked
        assertEquals(Pause.Available(3 * minute, 3, 3), lapsed.pause)
        assertNull(reserved.at(start.plus(11 * minute), three).begin())
        assertEquals(0, reserved.at(start.plus(11 * minute), three).session.usedPauses)
    }

    @Test
    fun `a pause is used up at the unlock, not at the hold`() {
        val reserved = session(hour).reserveAt(start, three)
        assertEquals(0, reserved.usedPauses)
        assertEquals(1, reserved.beginAt(start.plus(5 * second), three).usedPauses)
    }

    @Test
    fun `a pause never runs past the end and the end never moves`() {
        val s = session(hour)
        val paused = s.pauseAt(start.plus(57 * minute), open)
        val state = paused.stateAt(start.plus(57 * minute), open) as LockState.Paused
        assertEquals(3 * minute, state.pauseLeftMs)
        assertTrue(state.endsLock)
        assertEquals(s.endElapsed, paused.endElapsed)
        assertNull(paused.resolve(start.plus(hour), open))
        val waiting = s.reserveAt(start.plus(58 * minute), open).stateAt(start.plus(58 * minute), open) as LockState.Reserved
        assertEquals(2 * minute, waiting.pauseMs)
        val normal = s.pauseAt(start.plus(10 * minute), open).stateAt(start.plus(10 * minute), open) as LockState.Paused
        assertFalse(normal.endsLock)
        assertEquals(start.wall + hour, normal.endAt)
    }

    @Test
    fun `nothing else can be reserved or begun out of order`() {
        val s = session(hour)
        assertNull(s.at(start, open).begin())
        val reserved = s.reserveAt(start, open)
        assertNull(reserved.at(start, open).reserve())
        val paused = reserved.beginAt(start, open)
        assertNull(paused.at(start.plus(minute), open).reserve())
        assertNull(paused.at(start.plus(minute), open).begin())
    }

    @Test
    fun `lock again ends a pause early and keeps it used`() {
        val paused = session(hour).pauseAt(start, three)
        val locked = paused.at(start.plus(minute), three).lockAgain()!!
        val state = locked.stateAt(start.plus(minute), three) as LockState.Locked
        assertEquals(1, locked.usedPauses)
        assertEquals(Pause.Available(3 * minute, 2, 3), state.pause)
    }

    @Test
    fun `lock again during a reservation returns the pause`() {
        val reserved = session(hour).reserveAt(start, three)
        val cancelled = reserved.at(start.plus(second), three).lockAgain()!!
        assertEquals(0, cancelled.usedPauses)
        assertEquals(Pause.Available(3 * minute, 3, 3), (cancelled.stateAt(start.plus(second), three) as LockState.Locked).pause)
        assertNull(session(hour).at(start, three).lockAgain())
    }

    @Test
    fun `open allows a pause any time, again after each one`() {
        var s = session(hour)
        var now = start
        repeat(8) {
            assertEquals(Pause.Available(5 * minute, null, null), (s.stateAt(now, open) as LockState.Locked).pause)
            s = s.pauseAt(now, open)
            now = now.plus(5 * minute)
        }
        assertEquals(8, s.at(now, open).session.usedPauses)
        assertNull(open.pauseCount(hour))
    }

    @Test
    fun `three allows three pauses in the whole lock`() {
        var s = session(4 * hour)
        var now = start
        for (left in 3 downTo 1) {
            assertEquals(Pause.Available(3 * minute, left, 3), (s.stateAt(now, three) as LockState.Locked).pause)
            s = s.pauseAt(now, three)
            now = now.plus(3 * minute)
        }
        assertEquals(Pause.NoneLeft, (s.stateAt(now, three) as LockState.Locked).pause)
        assertNull(s.at(now, three).reserve())
        assertEquals(3, three.pauseCount(4 * hour))
    }

    @Test
    fun `sealed has no pauses at any duration`() {
        val s = Session.start(start, 24 * hour, "sealed", minDuration)!!
        assertEquals(Pause.NoPauses, (s.stateAt(start, sealed) as LockState.Locked).pause)
        assertNull(s.at(start, sealed).reserve())
        assertEquals(0, sealed.pauseCount(24 * hour))
    }

    @Test
    fun `hourly has one pause per started hour`() {
        assertEquals(1, hourly.pauseCount(5 * minute))
        assertEquals(1, hourly.pauseCount(59 * minute))
        assertEquals(1, hourly.pauseCount(hour))
        assertEquals(2, hourly.pauseCount(hour + minute))
        assertEquals(2, hourly.pauseCount(2 * hour))
        assertEquals(3, hourly.pauseCount(2 * hour + 5 * minute))
        assertEquals(24, hourly.pauseCount(24 * hour))
    }

    @Test
    fun `hourly windows are cut from the start and unused ones do not carry over`() {
        val s = session(3 * hour)
        val used = s.pauseAt(start.plus(10 * minute), hourly)
        val after = used.stateAt(start.plus(20 * minute), hourly) as LockState.Locked
        assertEquals(Pause.NotYet(start.wall + hour, 40 * minute), after.pause)
        assertEquals(40 * minute, used.at(start.plus(20 * minute), hourly).nextChangeMs)
        assertNull(used.at(start.plus(hour - 1), hourly).reserve())
        assertTrue((used.stateAt(start.plus(hour), hourly) as LockState.Locked).pause is Pause.Available)
        val inThird = used.pauseAt(start.plus(2 * hour + 5 * minute), hourly)
        assertEquals(Pause.NoneLeft, (inThird.stateAt(start.plus(2 * hour + 10 * minute), hourly) as LockState.Locked).pause)
    }

    @Test
    fun `an hourly pause counts in the hour where the hold completed`() {
        val s = session(3 * hour)
        val reserved = s.reserveAt(start.plus(hour - 10 * second), hourly)
        val paused = reserved.beginAt(start.plus(hour + 10 * second), hourly)
        val after = paused.stateAt(start.plus(hour + 2 * minute), hourly) as LockState.Locked
        assertTrue(after.pause is Pause.Available)
    }

    @Test
    fun `a lapsed hourly reservation returns the pause to its own hour only`() {
        val reserved = session(3 * hour).reserveAt(start.plus(10 * minute), hourly)
        assertTrue((reserved.stateAt(start.plus(11 * minute), hourly) as LockState.Locked).pause is Pause.Available)
    }

    @Test
    fun `hourly says none left when the next hour starts at or after the end`() {
        val exact = session(2 * hour).pauseAt(start.plus(hour + minute), hourly)
        assertEquals(Pause.NoneLeft, (exact.stateAt(start.plus(hour + 5 * minute), hourly) as LockState.Locked).pause)
        val partial = session(hour + 5 * minute).pauseAt(start.plus(10 * minute), hourly)
        assertEquals(Pause.NotYet(start.wall + hour, 45 * minute), (partial.stateAt(start.plus(15 * minute), hourly) as LockState.Locked).pause)
    }

    @Test
    fun `a lock shorter than an hour has one hourly pause`() {
        val s = session(30 * minute)
        assertTrue((s.stateAt(start, hourly) as LockState.Locked).pause is Pause.Available)
        val used = s.pauseAt(start, hourly)
        assertEquals(Pause.NoneLeft, (used.stateAt(start.plus(2 * minute), hourly) as LockState.Locked).pause)
    }

    @Test
    fun `the hourly allowance survives a reboot`() {
        val used = session(3 * hour).pauseAt(start.plus(10 * minute), hourly).at(start.plus(15 * minute), hourly).session
        val state = used.stateAt(rebooted(start.wall + 20 * minute), hourly) as LockState.Locked
        assertEquals(Pause.NotYet(start.wall + hour, 40 * minute), state.pause)
    }

    @Test
    fun `after a reboot the pause end follows the same clamp`() {
        val paused = session(hour).pauseAt(start.plus(10 * minute), open).at(start.plus(11 * minute), open).session
        val tampered = paused.stateAt(rebooted(start.wall - hour), open) as LockState.Paused
        assertEquals(4 * minute, tampered.pauseLeftMs)
        val honest = paused.stateAt(rebooted(start.wall + 13 * minute), open) as LockState.Paused
        assertEquals(2 * minute, honest.pauseLeftMs)
        assertTrue(paused.stateAt(rebooted(start.wall + 15 * minute), open) is LockState.Locked)
    }

    @Test
    fun `a reservation does not survive a reboot that takes longer than its window`() {
        val reserved = session(hour).reserveAt(start.plus(10 * minute), open)
        assertTrue(reserved.stateAt(rebooted(start.wall + 12 * minute), open) is LockState.Locked)
    }

    @Test
    fun `the next change is the nearest of pause end, lapse, next window and end`() {
        val s = session(hour)
        assertEquals(hour, s.at(start, open).nextChangeMs)
        assertEquals(Session.RESERVATION_MS, s.reserveAt(start, open).at(start, open).nextChangeMs)
        assertEquals(5 * minute, s.pauseAt(start, open).at(start, open).nextChangeMs)
        assertEquals(2 * minute, s.pauseAt(start.plus(58 * minute), open).at(start.plus(58 * minute), open).nextChangeMs)
    }

    @Test
    fun `corrupt state is rejected`() {
        val s = session(hour)
        assertTrue(s.isValid)
        assertFalse(s.copy(durationMs = 25 * hour, remaining = hour).isValid)
        assertFalse(s.copy(remaining = 2 * hour).isValid)
        assertFalse(s.copy(pauseEnd = 2 * hour).isValid)
        assertFalse(s.copy(usedPauses = -1).isValid)
    }

    @Test
    fun `a new lock stores both ends, the boot and a first checkpoint`() {
        val s = session(hour)
        assertEquals(start.wall + hour, s.endWall)
        assertEquals(start.elapsed + hour, s.endElapsed)
        assertEquals(start.bootCount, s.bootCount)
        assertEquals(hour, s.remaining)
        assertEquals(0, s.usedPauses)
        assertEquals(Session.NONE, s.reservedAt)
        assertEquals(Session.NONE, s.pauseEnd)
    }

    @Test
    fun `every pause change writes a fresh checkpoint`() {
        val shifted = start.plus(10 * minute, wallShift = hour)
        val reserved = session(hour).reserveAt(shifted, open)
        assertEquals(50 * minute, reserved.remaining)
        assertEquals(shifted.wall + 50 * minute, reserved.endWall)
        val later = shifted.plus(20 * second)
        val paused = reserved.beginAt(later, open)
        assertEquals(50 * minute - 20 * second, paused.remaining)
        val again = paused.at(later.plus(minute), open).lockAgain()!!
        assertEquals(49 * minute - 20 * second, again.remaining)
        assertEquals(later.wall + minute + again.remaining, again.endWall)
    }

    @Test
    fun `an unlock outside a pause locks, during a pause it stays open`() {
        val s = session(hour)
        assertEquals(Enforcement.Lock, s.at(start, three).unlocked(present = true))
        assertEquals(Enforcement.Lock, s.at(start, three).unlocked(present = false))
        assertEquals(Enforcement.Lock, s.at(start, sealed).unlocked(present = true))
        val paused = s.pauseAt(start, three)
        assertEquals(Enforcement.Stay, paused.at(start.plus(minute), three).unlocked(present = true))
        assertEquals(Enforcement.Stay, paused.at(start.plus(minute), three).unlocked(present = false))
        assertEquals(Enforcement.Lock, paused.at(start.plus(3 * minute), three).unlocked(present = false))
    }

    @Test
    fun `only the unlock itself starts a reserved pause, anything else finding it open locks`() {
        val reserved = session(hour).reserveAt(start, three)
        val begin = reserved.at(start.plus(5 * second), three).unlocked(present = true) as Enforcement.Begin
        assertEquals(1, begin.session.usedPauses)
        assertTrue(begin.session.stateAt(start.plus(5 * second), three) is LockState.Paused)
        assertEquals(Enforcement.Lock, reserved.at(start.plus(5 * second), three).unlocked(present = false))
        assertEquals(Enforcement.Lock, reserved.at(start.plus(minute), three).unlocked(present = true))
    }

    @Test
    fun `a reservation lapses exactly 60 seconds after the hold`() {
        val reserved = session(hour).reserveAt(start.plus(minute), open)
        assertNotNull(reserved.at(start.plus(2 * minute - 1), open).begin())
        assertNull(reserved.at(start.plus(2 * minute), open).begin())
    }

    @Test
    fun `a reservation in the last minute ends with the lock`() {
        val s = session(hour)
        val reserved = s.reserveAt(start.plus(hour - 30 * second), three)
        val state = reserved.stateAt(start.plus(hour - 10 * second), three) as LockState.Reserved
        assertEquals(10 * second, state.pauseMs)
        assertEquals(10 * second, reserved.at(start.plus(hour - 10 * second), three).nextChangeMs)
        assertNull(reserved.resolve(start.plus(hour), three))
    }

    @Test
    fun `a pause that reaches the end is shown as ending the lock`() {
        val s = session(hour)
        val exact = s.pauseAt(start.plus(55 * minute), open).stateAt(start.plus(55 * minute), open) as LockState.Paused
        assertEquals(5 * minute, exact.pauseLeftMs)
        assertTrue(exact.endsLock)
        val before = s.pauseAt(start.plus(55 * minute - 1), open).stateAt(start.plus(55 * minute - 1), open) as LockState.Paused
        assertFalse(before.endsLock)
    }

    @Test
    fun `the available pause is cut to the time left`() {
        val s = session(hour)
        assertEquals(Pause.Available(2 * minute, 3, 3), (s.stateAt(start.plus(58 * minute), three) as LockState.Locked).pause)
        assertEquals(Pause.Available(5 * minute, null, null), (s.stateAt(start.plus(55 * minute), open) as LockState.Locked).pause)
    }

    @Test
    fun `lock again uses up the pause in total and per window`() {
        val three = session(4 * hour).pauseAt(start, this.three)
        val locked = three.at(start.plus(10 * second), this.three).lockAgain()!!
        assertEquals(Pause.Available(3 * minute, 2, 3), (locked.stateAt(start.plus(10 * second), this.three) as LockState.Locked).pause)
        val hourlyPaused = session(4 * hour).pauseAt(start, hourly)
        val hourlyLocked = hourlyPaused.at(start.plus(10 * second), hourly).lockAgain()!!
        assertTrue((hourlyLocked.stateAt(start.plus(10 * second), hourly) as LockState.Locked).pause is Pause.NotYet)
    }

    @Test
    fun `an hourly hold exactly on the boundary belongs to the new hour`() {
        val s = session(3 * hour)
        val onBoundary = s.pauseAt(start.plus(hour), hourly)
        assertEquals(hour, onBoundary.lastHold)
        val after = onBoundary.stateAt(start.plus(hour + 2 * minute), hourly) as LockState.Locked
        assertEquals(Pause.NotYet(start.wall + 2 * hour, hour - 2 * minute), after.pause)
        val justBefore = s.pauseAt(start.plus(hour - 1), hourly)
        assertTrue((justBefore.stateAt(start.plus(hour + 2 * minute), hourly) as LockState.Locked).pause is Pause.Available)
    }

    @Test
    fun `an unused hour does not give the next hour two pauses`() {
        val s = session(3 * hour)
        val first = s.pauseAt(start.plus(hour + 5 * minute), hourly)
        val state = first.stateAt(start.plus(hour + 10 * minute), hourly) as LockState.Locked
        assertTrue(state.pause is Pause.NotYet)
        assertNull(first.at(start.plus(hour + 10 * minute), hourly).reserve())
    }

    @Test
    fun `a pause running into the next hour leaves that hour its own pause`() {
        val s = session(3 * hour)
        val paused = s.pauseAt(start.plus(hour - 30 * second), hourly)
        assertTrue(paused.stateAt(start.plus(hour + 10 * second), hourly) is LockState.Paused)
        val after = paused.stateAt(start.plus(hour + 30 * second), hourly) as LockState.Locked
        assertTrue(after.pause is Pause.Available)
    }

    @Test
    fun `the last hourly window is shorter and holds one pause`() {
        val s = session(2 * hour + 30 * minute)
        val used = s.pauseAt(start.plus(2 * hour), hourly)
        assertEquals(Pause.NoneLeft, (used.stateAt(start.plus(2 * hour + 5 * minute), hourly) as LockState.Locked).pause)
        val earlier = s.pauseAt(start.plus(hour + 10 * minute), hourly)
        assertEquals(Pause.NotYet(start.wall + 2 * hour, 45 * minute), (earlier.stateAt(start.plus(hour + 15 * minute), hourly) as LockState.Locked).pause)
        assertEquals(45 * minute, earlier.at(start.plus(hour + 15 * minute), hourly).nextChangeMs)
    }

    @Test
    fun `a three pause reserved but lapsed is not counted, and the fourth hold is refused`() {
        var s = session(4 * hour)
        var now = start
        s = s.reserveAt(now, three)
        now = now.plus(Session.RESERVATION_MS)
        assertEquals(Pause.Available(3 * minute, 3, 3), (s.stateAt(now, three) as LockState.Locked).pause)
        repeat(3) {
            s = s.pauseAt(now, three)
            now = now.plus(3 * minute)
        }
        assertEquals(Pause.NoneLeft, (s.stateAt(now, three) as LockState.Locked).pause)
        assertNull(s.at(now, three).reserve())
        assertEquals(Enforcement.Lock, s.at(now, three).unlocked(present = true))
    }

    @Test
    fun `after a reboot a reservation keeps the rest of its 60 seconds on the clamped clock`() {
        val reserved = session(hour).reserveAt(start.plus(10 * minute), open).at(start.plus(10 * minute + 10 * second), open).session
        val back = reserved.stateAt(rebooted(start.wall + 10 * minute + 30 * second), open) as LockState.Reserved
        assertEquals(30 * second, back.lapsesInMs)
        val tampered = reserved.stateAt(rebooted(start.wall - hour), open) as LockState.Reserved
        assertEquals(50 * second, tampered.lapsesInMs)
    }

    @Test
    fun `after a reboot the remaining time follows the checkpoint, not the original end`() {
        val s = session(hour)
        val checkpoint = s.at(start.plus(30 * minute), open).session
        val rebootedLate = rebooted(start.wall + 30 * minute + 5 * minute)
        assertEquals(25 * minute, checkpoint.at(rebootedLate, open).left)
        assertEquals(start.wall + hour, checkpoint.endsAt(rebootedLate))
    }

    @Test
    fun `after a reboot the clamp also holds when no checkpoint followed the start`() {
        val s = session(hour)
        assertEquals(hour, s.at(rebooted(start.wall - 2 * hour), open).left)
        assertNull(s.resolve(rebooted(start.wall + hour), open))
    }

    @Test
    fun `two reboots in a row keep clamping to the latest checkpoint`() {
        val first = session(hour).at(rebooted(start.wall + 20 * minute), open).session
        val secondBoot = Clock(start.wall - 5 * hour, 3_000L, start.bootCount + 2)
        assertEquals(40 * minute, first.at(secondBoot, open).left)
    }

    @Test
    fun `every level in the list is well formed and runs a whole lock`() {
        assertTrue(Presets.all.isNotEmpty())
        assertEquals(Presets.all.size, Presets.all.map { it.id }.toSet().size)
        assertEquals(Presets.default, Presets.find(Presets.default.id))
        assertNull(Presets.find("missing"))
        for (preset in Presets.all) {
            val rules = preset.rules
            assertEquals(rules.hasPauses, rules.pauseMs > 0)
            rules.windowMs?.let { assertTrue(rules.pauseMs in 1 until it) }
            val s = Session.start(start, Session.MAX_DURATION_MS, preset.id, minDuration)!!
            val pause = (s.stateAt(start, rules) as LockState.Locked).pause
            assertEquals(rules.hasPauses, pause is Pause.Available)
            assertNull(s.resolve(start.plus(Session.MAX_DURATION_MS), rules))
        }
    }

    @Test
    fun `levels form a progression at every duration`() {
        val step = 60_000L
        for (durationMs in step..Session.MAX_DURATION_MS step step) {
            Presets.all.zipWithNext().forEach { (looser, stricter) ->
                val a = looser.rules.at(durationMs).pauseCount(durationMs) ?: Int.MAX_VALUE
                val b = stricter.rules.at(durationMs).pauseCount(durationMs) ?: Int.MAX_VALUE
                assertTrue("${stricter.id} allows more than ${looser.id} at $durationMs", b <= a)
                assertTrue("${stricter.id} pauses longer than ${looser.id}", stricter.rules.pauseMs <= looser.rules.pauseMs)
            }
        }
    }

    @Test
    fun `pause counts follow the spec table`() {
        fun PresetRules.count(durationMs: Long) = at(durationMs).pauseCount(durationMs)
        assertNull(open.count(8 * hour))
        assertEquals(listOf(3, 3, 3, 4, 8), listOf(45 * minute, 2 * hour, 3 * hour, 3 * hour + 1, 8 * hour).map { hourlyLevel.count(it) })
        assertEquals(listOf(3, 3, 3, 3, 3), listOf(5 * minute, 45 * minute, 2 * hour, 4 * hour, 8 * hour).map { threeTimes.count(it) })
        assertEquals(listOf(0, 0, 0), listOf(45 * minute, 2 * hour, 8 * hour).map { sealed.count(it) })
        assertNull(hourlyLevel.at(3 * hour).windowMs)
        assertEquals(hour, hourlyLevel.at(3 * hour + 1).windowMs)
        assertEquals(5, PresetRules(minute, cap = 5).pauseCount(5 * minute))
    }

    @Test
    fun `three times allows three pauses at any time`() {
        var s = session(hour)
        var now = start
        for (left in 3 downTo 1) {
            assertEquals(Pause.Available(minute, left, 3), (s.stateAt(now, threeTimes) as LockState.Locked).pause)
            s = s.pauseAt(now, threeTimes)
            now = now.plus(2 * minute)
        }
        assertEquals(Pause.NoneLeft, (s.stateAt(now, threeTimes) as LockState.Locked).pause)
        assertNull(s.at(now, threeTimes).reserve())
    }

    @Test
    fun `hourly gives a lock of three hours or less three pauses at any time`() {
        var s = session(hour)
        var now = start
        repeat(3) {
            assertTrue((s.stateAt(now, hourlyLevel) as LockState.Locked).pause is Pause.Available)
            s = s.pauseAt(now, hourlyLevel)
            now = now.plus(2 * minute)
        }
        assertEquals(Pause.NoneLeft, (s.stateAt(now, hourlyLevel) as LockState.Locked).pause)
    }

    @Test
    fun `hourly over three hours keeps one pause each hour`() {
        val s = session(4 * hour).pauseAt(start.plus(10 * minute), hourlyLevel)
        assertEquals(Pause.NotYet(start.wall + hour, 40 * minute), (s.stateAt(start.plus(20 * minute), hourlyLevel) as LockState.Locked).pause)
        assertEquals(Pause.Available(minute, null, null, start.wall + 2 * hour), (s.stateAt(start.plus(hour), hourlyLevel) as LockState.Locked).pause)
    }

    @Test
    fun `a clock set back before a reboot ends the lock early by at most the shift, never late`() {
        val shifted = session(hour).at(start.plus(10 * minute, wallShift = -3 * hour), open).session
        assertEquals(start.wall - 3 * hour + hour, shifted.endWall)
        assertEquals(start.wall + hour, shifted.startEndWall)
        assertNull(shifted.resolve(rebooted(start.wall + 20 * minute), open))
        assertEquals(50 * minute, shifted.at(rebooted(start.wall - 3 * hour + 10 * minute), open).left)
        val small = session(hour).at(start.plus(10 * minute, wallShift = -minute), open).session
        assertEquals(39 * minute, small.at(rebooted(start.wall + 20 * minute), open).left)
    }

    @Test
    fun `a clock set forward before a reboot ends the lock early by at most the shift, never late`() {
        val shifted = session(hour).at(start.plus(10 * minute, wallShift = 5 * minute), open).session
        assertEquals(45 * minute, shifted.at(rebooted(start.wall + 5 * minute + 10 * minute), open).left)
        assertEquals(40 * minute, shifted.at(rebooted(start.wall + 20 * minute), open).left)
    }

    @Test
    fun `the time the phone was off counts after a reboot with the clock still set back`() {
        val back = session(hour).at(start.plus(10 * minute, wallShift = -hour), open).session
        val shutdown = back.at(Clock(start.wall - hour + 20 * minute, start.elapsed + 20 * minute, start.bootCount), open).session
        assertEquals(40 * minute, shutdown.remaining)
        val boot = rebooted(start.wall - hour + 20 * minute + 18 * second)
        val after = shutdown.at(boot, open)
        assertEquals(40 * minute - 18 * second, after.left)
        val fixed = Clock(start.wall + 30 * minute + 18 * second, boot.elapsed + 10 * minute, boot.bootCount)
        assertEquals(start.wall + hour, after.session.endsAt(fixed))
    }

    @Test
    fun `a clock reset by a reboot is corrected when the real time arrives and the lock never runs long`() {
        val asleep = session(8 * hour)
        val boot = rebooted(start.wall - 365L * 24 * hour)
        val stale = asleep.at(boot, open)
        assertEquals(8 * hour, stale.left)
        val later = Clock(start.wall + 10 * hour, boot.elapsed + minute, boot.bootCount)
        assertNull(stale.session.resolve(later, open))
        val earlier = Clock(start.wall + 6 * hour, boot.elapsed + minute, boot.bootCount)
        val corrected = stale.session.at(earlier, open)
        assertEquals(2 * hour, corrected.left)
        assertEquals(Session.NONE, corrected.session.trustEnd)
    }

    @Test
    fun `a second reboot keeps the end trusted before the clock went wrong`() {
        val boot = rebooted(start.wall - 365L * 24 * hour)
        val first = session(8 * hour).at(boot, open).session
        val second = first.at(Clock(boot.wall + hour, 2_000L, boot.bootCount + 1), open).session
        assertEquals(7 * hour, second.remaining)
        assertEquals(start.wall + 8 * hour, second.trustEnd)
        assertNull(second.resolve(Clock(start.wall + 9 * hour, 3_000L, boot.bootCount + 1), open))
    }

    @Test
    fun `the shipped levels are the spec table`() {
        assertEquals(listOf("any", "hourly", "three", "none"), Presets.all.map { it.id })
        val (any, hourlyLevel, threeLevel, none) = Presets.all.map { it.rules }
        assertEquals(listOf(Tuning.LONG_PAUSE_MS, null, null), listOf(any.pauseMs, any.windowMs, any.cap))
        assertEquals(listOf(Tuning.SHORT_PAUSE_MS, Tuning.HOUR_MS, null), listOf(hourlyLevel.pauseMs, hourlyLevel.windowMs, hourlyLevel.cap))
        assertEquals(3, hourlyLevel.floor)
        assertEquals(listOf(Tuning.SHORT_PAUSE_MS, null), listOf(threeLevel.pauseMs, threeLevel.windowMs))
        assertEquals(3, threeLevel.cap)
        assertEquals(0, none.cap)
        assertFalse(none.hasPauses)
    }

    @Test
    fun `network time bounds the end across a reboot with the clock set back`() {
        val net = 7_000_000_000L
        val startNet = Clock(start.wall, start.elapsed, start.bootCount, network = net)
        val stale = Session.start(startNet, 8 * hour, "x", minDuration)!!.at(Clock(start.wall + 2 * hour, start.elapsed + 2 * hour, start.bootCount, net + 2 * hour), open).session
        assertEquals(6 * hour, stale.remaining)
        val afterReboot = Clock(start.wall + 5 * hour - 2 * hour, 5_000L, start.bootCount + 1, network = net + 5 * hour)
        assertEquals(3 * hour, stale.at(afterReboot, open).left)
        assertNull(stale.resolve(Clock(start.wall + 6 * hour, 5_000L, start.bootCount + 1, network = net + 8 * hour), open))
    }

    @Test
    fun `without network time the time left never exceeds the checkpoint`() {
        val stale = session(8 * hour).at(start.plus(2 * hour), open).session
        assertEquals(Session.NONE, stale.networkEnd)
        assertEquals(5 * hour, stale.at(rebooted(start.wall + 5 * hour - 2 * hour), open).left)
        assertEquals(6 * hour, stale.at(rebooted(start.wall - 10 * hour), open).left)
    }

    @Test
    fun `network time found after the start bounds the rest of the lock`() {
        val net = 7_000_000_000L
        val later = session(hour).at(Clock(start.wall + 10 * minute, start.elapsed + 10 * minute, start.bootCount, net), open).session
        assertEquals(net + 50 * minute, later.networkEnd)
        assertEquals(10 * minute, later.at(Clock(start.wall, 5_000L, start.bootCount + 1, net + 40 * minute), open).left)
    }

    @Test
    fun `ending early waits 5 minutes and keeps the time up to the end of the wait`() {
        val s = session(hour)
        val ending = s.endAt(start.plus(10 * minute))
        val state = ending.resolve(start.plus(12 * minute), open, wait)!!.state as LockState.EndingEarly
        assertEquals(3 * minute, state.waitLeftMs)
        assertEquals(start.wall + 15 * minute, state.endsEarlyAt)
        assertEquals(start.wall + hour, state.endAt)
        assertEquals(3 * minute, ending.resolve(start.plus(12 * minute), open, wait)!!.nextChangeMs)
        assertNotNull(ending.resolve(start.plus(15 * minute - 1), open, wait))
        assertNull(ending.resolve(start.plus(15 * minute), open, wait))
        val over = ending.over(start.plus(15 * minute + 20 * second))!!
        assertEquals(EndReason.Early, over.reason)
        assertEquals(start.wall + 15 * minute, over.endedAt)
        assertEquals(start.wall + hour, over.plannedEnd)
        assertEquals(15 * minute, over.keptMs)
    }

    @Test
    fun `keep locked cancels the wait and the lock runs to its end`() {
        val ending = session(hour).endAt(start.plus(10 * minute))
        val kept = ending.resolve(start.plus(13 * minute), open, wait)!!.lockAgain()!!
        assertEquals(Session.NONE, kept.earlyEnd)
        val locked = kept.resolve(start.plus(20 * minute), open, wait)!!.state as LockState.Locked
        assertTrue(locked.endEarly is EndEarly.Available)
        assertNull(kept.over(start.plus(20 * minute)))
        assertEquals(EndReason.Time, kept.over(start.plus(hour))!!.reason)
        assertNotNull(kept.endAt(start.plus(30 * minute)))
    }

    @Test
    fun `ending early is offered when locked or paused, not strict and more than the wait is left`() {
        val s = session(hour)
        assertEquals(EndEarly.Available(wait, start.wall + 10 * minute + wait), (s.resolve(start.plus(10 * minute), open, wait)!!.state as LockState.Locked).endEarly)
        assertEquals(EndEarly.TooLate, (s.resolve(start.plus(hour - wait), open, wait)!!.state as LockState.Locked).endEarly)
        assertNull(s.resolve(start.plus(hour - wait), open, wait)!!.requestEnd())
        assertNotNull(s.resolve(start.plus(hour - wait - 1), open, wait)!!.requestEnd())
        val strict = Session.start(start, hour, "x", minDuration, strict = true)!!
        assertEquals(EndEarly.Strict, (strict.resolve(start, open, wait)!!.state as LockState.Locked).endEarly)
        assertNull(strict.resolve(start, open, wait)!!.requestEnd())
        assertNull(s.reserveAt(start, open).resolve(start, open, wait)!!.requestEnd())
        val ending = s.endAt(start)
        assertNull(ending.resolve(start.plus(minute), open, wait)!!.requestEnd())
    }

    @Test
    fun `ending early during a pause ends the pause and starts the wait`() {
        val paused = session(hour).pauseAt(start.plus(10 * minute), open).resolve(start.plus(11 * minute), open, wait)!!
        assertEquals(EndEarly.Available(wait, start.wall + 11 * minute + wait), (paused.state as LockState.Paused).endEarly)
        val ending = paused.requestEnd()!!
        assertEquals(Session.NONE, ending.pauseEnd)
        assertEquals(1, ending.usedPauses)
        val during = ending.resolve(start.plus(12 * minute), open, wait)!!
        assertTrue(during.state is LockState.EndingEarly)
        assertEquals(Enforcement.Lock, during.unlocked(present = false))
        assertEquals(EndReason.Early, ending.over(start.plus(16 * minute))!!.reason)
        val strict = Session.start(start, hour, "x", minDuration, strict = true)!!.pauseAt(start, open).resolve(start.plus(minute), open, wait)!!
        assertEquals(EndEarly.Strict, (strict.state as LockState.Paused).endEarly)
        assertNull(strict.requestEnd())
        val late = session(hour).pauseAt(start.plus(hour - 3 * minute), open).resolve(start.plus(hour - 2 * minute), open, wait)!!
        assertEquals(EndEarly.TooLate, (late.state as LockState.Paused).endEarly)
        assertNull(late.requestEnd())
    }

    @Test
    fun `strict holds across checkpoints and reboots`() {
        val strict = Session.start(start, hour, "x", minDuration, strict = true)!!
        val checkpoint = strict.at(start.plus(10 * minute), open).session
        assertTrue(checkpoint.strict)
        val after = checkpoint.resolve(rebooted(start.wall + 20 * minute), open, wait)!!
        assertEquals(EndEarly.Strict, (after.state as LockState.Locked).endEarly)
        assertTrue(after.session.strict)
    }

    @Test
    fun `during the wait every unlock locks and no pause can be held`() {
        val ending = session(hour).endAt(start.plus(10 * minute), three)
        val during = ending.resolve(start.plus(11 * minute), three, wait)!!
        assertEquals(Enforcement.Lock, during.unlocked(present = true))
        assertEquals(Enforcement.Lock, during.unlocked(present = false))
        assertNull(during.reserve())
        assertNull(during.begin())
        assertEquals(0, during.session.usedPauses)
    }

    @Test
    fun `the wait follows elapsed time on the same boot whatever the wall clock does`() {
        val ending = session(hour).endAt(start.plus(10 * minute))
        val back = ending.resolve(start.plus(12 * minute, wallShift = -5 * hour), open, wait)!!.state as LockState.EndingEarly
        assertEquals(3 * minute, back.waitLeftMs)
        assertNull(ending.resolve(start.plus(15 * minute, wallShift = -5 * hour), open, wait))
        assertNotNull(ending.resolve(start.plus(14 * minute, wallShift = 30 * hour), open, wait))
    }

    @Test
    fun `a wait survives a reboot and never ends later than it would have`() {
        val checkpoint = session(hour).endAt(start.plus(10 * minute)).at(start.plus(12 * minute), open).session
        val honest = checkpoint.resolve(rebooted(start.wall + 13 * minute), open, wait)!!.state as LockState.EndingEarly
        assertEquals(2 * minute, honest.waitLeftMs)
        val tampered = checkpoint.resolve(rebooted(start.wall - 3 * hour), open, wait)!!.state as LockState.EndingEarly
        assertEquals(3 * minute, tampered.waitLeftMs)
        assertNull(checkpoint.resolve(rebooted(start.wall + 15 * minute), open, wait))
        val over = checkpoint.over(rebooted(start.wall + 40 * minute))!!
        assertEquals(EndReason.Early, over.reason)
        assertEquals(start.wall + 15 * minute, over.endedAt)
        assertEquals(15 * minute, over.keptMs)
    }

    @Test
    fun `a clock set forward during the wait ends it early after a reboot, never late`() {
        val checkpoint = session(hour).endAt(start.plus(10 * minute)).at(start.plus(11 * minute, wallShift = 2 * minute), open).session
        val after = checkpoint.resolve(rebooted(start.wall + 14 * minute), open, wait)!!.state as LockState.EndingEarly
        assertEquals(minute, after.waitLeftMs)
        assertNull(checkpoint.resolve(rebooted(start.wall + 15 * minute), open, wait))
        assertTrue(checkpoint.over(rebooted(start.wall + 15 * minute))!!.endedAt <= start.wall + 15 * minute)
    }

    @Test
    fun `picked up long after both the wait and the end, the lock still ended early at the wait`() {
        val ending = session(hour).endAt(start.plus(50 * minute))
        val over = ending.over(start.plus(3 * hour))!!
        assertEquals(EndReason.Early, over.reason)
        assertEquals(start.wall + 55 * minute, over.endedAt)
        assertEquals(55 * minute, over.keptMs)
    }

    @Test
    fun `a lock that runs out keeps its whole duration and ends at the planned time`() {
        val s = session(hour)
        assertNull(s.over(start.plus(hour - 1)))
        val over = s.over(start.plus(hour + 7 * minute))!!
        assertEquals(EndReason.Time, over.reason)
        assertEquals(start.wall + hour, over.endedAt)
        assertEquals(hour, over.keptMs)
        val paused = s.pauseAt(start.plus(10 * minute), open)
        assertEquals(hour, paused.over(start.plus(hour))!!.keptMs)
    }

    @Test
    fun `an interrupted lock keeps the time up to the interruption`() {
        val s = session(hour)
        val planned = s.endsAt(start.plus(20 * minute))
        assertEquals(20 * minute, s.keptMs(start.wall + 20 * minute, planned))
        assertEquals(0L, s.keptMs(start.wall - minute, planned))
        assertEquals(hour, s.keptMs(start.wall + 2 * hour, planned))
    }

    @Test
    fun `a corrupt wait is rejected`() {
        val s = session(hour)
        assertTrue(s.endAt(start).isValid)
        assertFalse(s.copy(earlyEnd = 2 * hour).isValid)
    }

    @Test
    fun `the end of a lock is a state with a kind`() {
        assertEquals(EndKind.Done, LockState.Finished(1L, EndReason.Time).kind)
        assertEquals(EndKind.Early, LockState.Finished(1L, EndReason.Early).kind)
        val interrupted = listOf(EndReason.Admin, EndReason.Stopped, EndReason.Fault, EndReason.Notifications, EndReason.ScreenLock, EndReason.Restricted)
        interrupted.forEach { assertEquals(EndKind.Interrupted, LockState.Finished(1L, it).kind) }
        assertTrue(LockState.Finished(1L, EndReason.Time).needsDone)
        assertTrue(LockState.Finished(1L, EndReason.Early).needsDone)
        assertFalse(LockState.Finished(1L, EndReason.Admin).needsDone)
        val finished = LockState.Finished(start.wall, EndReason.Time)
        assertFalse(finished.isLate(start.wall + 59 * second))
        assertTrue(finished.isLate(start.wall + minute))
    }

    @Test
    fun `a pause says how many are left after it and when the next one comes`() {
        val s = session(4 * hour)
        val first = (s.stateAt(start, three) as LockState.Locked).pause as Pause.Available
        assertEquals(2, first.leftAfter)
        val last = (s.pauseAt(start, three).pauseAt(start.plus(3 * minute), three).stateAt(start.plus(6 * minute), three) as LockState.Locked).pause as Pause.Available
        assertEquals(0, last.leftAfter)
        assertNull(((s.stateAt(start, open) as LockState.Locked).pause as Pause.Available).leftAfter)
        val hourlyNow = (s.stateAt(start.plus(10 * minute), hourly) as LockState.Locked).pause as Pause.Available
        assertEquals(start.wall + hour, hourlyNow.nextAt)
        assertNull(hourlyNow.leftAfter)
        val lastHour = (s.stateAt(start.plus(3 * hour + 10 * minute), hourly) as LockState.Locked).pause as Pause.Available
        assertNull(lastHour.nextAt)
        assertEquals(0, lastHour.leftAfter)
        val shortHourly = (session(2 * hour).stateAt(start, hourlyLevel) as LockState.Locked).pause as Pause.Available
        assertNull(shortHourly.nextAt)
        assertEquals(2, shortHourly.leftAfter)
    }
}
