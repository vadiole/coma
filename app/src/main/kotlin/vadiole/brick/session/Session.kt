package vadiole.brick.session

import vadiole.brick.Tuning

class PresetRules(val pauseMs: Long, val windowMs: Long? = null, val cap: Int? = null, val floor: Int? = null) {
    val hasPauses: Boolean get() = cap != 0

    fun at(durationMs: Long): PresetRules {
        val windows = windows(durationMs) ?: return this
        return if (floor != null && windows <= floor) PresetRules(pauseMs, cap = floor) else this
    }

    fun windows(durationMs: Long): Int? = windowMs?.let { ((durationMs + it - 1) / it).toInt() }

    fun pauseCount(durationMs: Long): Int? = listOfNotNull(windows(durationMs), cap).minOrNull()
}

class Clock(val wall: Long, val elapsed: Long, val bootCount: Int, val network: Long? = null)

enum class EndReason { Time, Admin, Notifications, ScreenLock, Fault, Restricted, Stopped, Early }

enum class EndKind { Done, Early, Interrupted }

class Over(val reason: EndReason, val endedAt: Long, val plannedEnd: Long, val keptMs: Long)

sealed interface Enforcement {
    data object Stay : Enforcement
    data object Lock : Enforcement
    class Begin(val session: Session) : Enforcement
}

sealed interface Pause {
    data class Available(val pauseMs: Long, val left: Int?, val total: Int?, val nextAt: Long? = null) : Pause {
        val leftAfter: Int? get() = left?.minus(1)
    }

    data class NotYet(val at: Long, val inMs: Long) : Pause
    data object NoneLeft : Pause
    data object NoPauses : Pause
}

sealed interface LockState {
    data object Idle : LockState

    data class Finished(val endedAt: Long, val reason: EndReason, val plannedEnd: Long = endedAt, val keptMs: Long = 0L) : LockState {
        val early: Boolean get() = reason != EndReason.Time

        val kind: EndKind
            get() = when (reason) {
                EndReason.Time -> EndKind.Done
                EndReason.Early -> EndKind.Early
                else -> EndKind.Interrupted
            }

        val needsDone: Boolean get() = kind != EndKind.Interrupted

        fun isLate(now: Long): Boolean = now - endedAt >= LATE_MS

        companion object {
            const val LATE_MS = 60_000L
        }
    }

    sealed interface Active : LockState {
        val endAt: Long
        val leftMs: Long
    }

    data class Locked(override val endAt: Long, override val leftMs: Long, val pause: Pause, val endEarly: EndEarly = EndEarly.TooLate) : Active

    data class Reserved(override val endAt: Long, override val leftMs: Long, val pauseMs: Long, val lapsesInMs: Long) : Active

    data class Paused(override val endAt: Long, override val leftMs: Long, val pauseEndAt: Long, val pauseLeftMs: Long, val endEarly: EndEarly = EndEarly.TooLate) : Active {
        val endsLock: Boolean get() = pauseLeftMs >= leftMs
    }

    data class EndingEarly(override val endAt: Long, override val leftMs: Long, val endsEarlyAt: Long, val waitLeftMs: Long) : Active
}

sealed interface EndEarly {
    data class Available(val waitMs: Long, val endsAt: Long) : EndEarly
    data object Strict : EndEarly
    data object TooLate : EndEarly
}

data class Session(
    val presetId: String,
    val durationMs: Long,
    val endWall: Long,
    val startEndWall: Long,
    val endElapsed: Long,
    val bootCount: Int,
    val remaining: Long,
    val usedPauses: Int = 0,
    val lastHold: Long = NONE,
    val reservedAt: Long = NONE,
    val pauseEnd: Long = NONE,
    val trustEnd: Long = NONE,
    val trustFrom: Long = NONE,
    val networkEnd: Long = NONE,
    val earlyEnd: Long = NONE,
    val strict: Boolean = false,
) {
    val isValid: Boolean
        get() = durationMs in 1..MAX_DURATION_MS && remaining in 0..durationMs && usedPauses >= 0 &&
            lastHold in NONE..durationMs && reservedAt in NONE..durationMs && pauseEnd in NONE..durationMs &&
            earlyEnd in NONE..durationMs

    private fun sameBoot(now: Clock) = bootCount >= 0 && now.bootCount == bootCount

    private fun trusts(now: Clock) = trustEnd != NONE && now.wall >= trustFrom

    private val wallEnd get() = minOf(endWall, startEndWall)

    private val checkpointWall get() = wallEnd - remaining

    fun left(now: Clock): Long {
        val left = when {
            sameBoot(now) -> endElapsed - now.elapsed
            trusts(now) -> trustEnd - now.wall
            else -> wallEnd - now.wall
        }.coerceAtMost(remaining)
        val trusted = if (trusts(now)) minOf(left, trustEnd - now.wall) else left
        val network = now.network ?: return trusted
        return if (networkEnd == NONE) trusted else minOf(trusted, networkEnd - network)
    }

    fun endsAt(now: Clock): Long = now.wall + left(now)

    fun over(now: Clock): Over? {
        val left = left(now)
        val offset = durationMs - left
        val planned = now.wall + left
        if (earlyEnd != NONE && offset >= earlyEnd) return Over(EndReason.Early, now.wall - (offset - earlyEnd), planned, earlyEnd)
        if (left <= 0) return Over(EndReason.Time, planned, planned, durationMs)
        return null
    }

    fun keptMs(endedAt: Long, plannedEnd: Long): Long = (durationMs - (plannedEnd - endedAt)).coerceIn(0, durationMs)

    fun resolve(now: Clock, rules: PresetRules, waitMs: Long = Tuning.EARLY_WAIT_MS): Resolved? {
        val left = left(now)
        if (left <= 0) return null
        val offset = durationMs - left
        if (earlyEnd != NONE && offset >= earlyEnd) return null
        val pauseEnd = pauseEnd.takeIf { it > offset } ?: NONE
        val reservedAt = reservedAt.takeIf { pauseEnd == NONE && it != NONE && offset < it + RESERVATION_MS } ?: NONE
        val suspect = trustEnd == NONE && !sameBoot(now) && now.wall < checkpointWall
        val session = copy(
            trustEnd = if (trusts(now)) NONE else if (suspect) wallEnd else trustEnd,
            trustFrom = if (trusts(now)) NONE else if (suspect) checkpointWall else trustFrom,
            endWall = now.wall + left,
            endElapsed = now.elapsed + left,
            bootCount = now.bootCount,
            remaining = left,
            reservedAt = reservedAt,
            pauseEnd = pauseEnd,
            networkEnd = if (networkEnd == NONE && now.network != null) now.network + left else networkEnd,
        )
        return Resolved(session, now, rules.at(durationMs), left, offset, waitMs)
    }

    companion object {
        const val NONE = -1L
        const val RESERVATION_MS = 60_000L
        const val MAX_DURATION_MS = 24 * 60 * 60_000L

        fun start(now: Clock, durationMs: Long, presetId: String, minDurationMs: Long = Tuning.MIN_DURATION_MS, strict: Boolean = false): Session? {
            if (durationMs !in minDurationMs..MAX_DURATION_MS) return null
            return Session(
                presetId = presetId,
                durationMs = durationMs,
                endWall = now.wall + durationMs,
                startEndWall = now.wall + durationMs,
                endElapsed = now.elapsed + durationMs,
                bootCount = now.bootCount,
                remaining = durationMs,
                networkEnd = now.network?.plus(durationMs) ?: NONE,
                strict = strict,
            )
        }
    }
}

class Resolved(
    val session: Session,
    now: Clock,
    private val rules: PresetRules,
    val left: Long,
    val offset: Long,
    private val waitMs: Long = Tuning.EARLY_WAIT_MS,
) {
    val state: LockState.Active
    val nextChangeMs: Long

    init {
        val endAt = now.wall + left
        when {
            session.earlyEnd != Session.NONE -> {
                val waitLeft = session.earlyEnd - offset
                state = LockState.EndingEarly(endAt, left, now.wall + waitLeft, waitLeft)
                nextChangeMs = waitLeft
            }
            session.pauseEnd != Session.NONE -> {
                val pauseLeft = session.pauseEnd - offset
                state = LockState.Paused(endAt, left, now.wall + pauseLeft, pauseLeft, endEarly(now))
                nextChangeMs = pauseLeft
            }
            session.reservedAt != Session.NONE -> {
                val lapsesIn = session.reservedAt + Session.RESERVATION_MS - offset
                state = LockState.Reserved(endAt, left, available(), lapsesIn)
                nextChangeMs = minOf(lapsesIn, left)
            }
            else -> {
                val pause = pause(now)
                state = LockState.Locked(endAt, left, pause, endEarly(now))
                nextChangeMs = if (pause is Pause.NotYet) minOf(pause.inMs, left) else left
            }
        }
    }

    private fun endEarly(now: Clock): EndEarly = when {
        session.strict -> EndEarly.Strict
        left <= waitMs -> EndEarly.TooLate
        else -> EndEarly.Available(waitMs, now.wall + waitMs)
    }

    private fun pause(now: Clock): Pause {
        val cap = rules.cap
        if (cap == 0) return Pause.NoPauses
        val used = session.usedPauses
        if (cap != null && used >= cap) return Pause.NoneLeft
        val windowMs = rules.windowMs ?: return Pause.Available(available(), cap?.minus(used), cap)
        val window = offset / windowMs
        if (session.lastHold != Session.NONE && session.lastHold / windowMs >= window) {
            val next = (window + 1) * windowMs
            return if (next >= session.durationMs) Pause.NoneLeft else Pause.NotYet(now.wall + next - offset, next - offset)
        }
        val next = (window + 1) * windowMs
        val nextAt = if (next < session.durationMs) now.wall + next - offset else null
        if (cap == null) return Pause.Available(available(), if (nextAt == null) 1 else null, null, nextAt)
        val windowsLeft = rules.windows(session.durationMs)!! - window.toInt()
        return Pause.Available(available(), minOf(cap - used, windowsLeft), rules.pauseCount(session.durationMs), nextAt)
    }

    private fun available() = minOf(rules.pauseMs, left)

    fun unlocked(present: Boolean): Enforcement = when (state) {
        is LockState.Paused -> Enforcement.Stay
        is LockState.Reserved -> if (present) Enforcement.Begin(begin()!!) else Enforcement.Lock
        is LockState.Locked, is LockState.EndingEarly -> Enforcement.Lock
    }

    fun requestEnd(): Session? {
        val endEarly = when (state) {
            is LockState.Locked -> state.endEarly
            is LockState.Paused -> state.endEarly
            else -> null
        } as? EndEarly.Available ?: return null
        return session.copy(earlyEnd = offset + endEarly.waitMs, pauseEnd = Session.NONE)
    }

    fun reserve(): Session? {
        val locked = state as? LockState.Locked ?: return null
        if (locked.pause !is Pause.Available) return null
        return session.copy(reservedAt = offset)
    }

    fun begin(): Session? {
        if (state !is LockState.Reserved) return null
        return session.copy(
            usedPauses = session.usedPauses + 1,
            lastHold = session.reservedAt,
            reservedAt = Session.NONE,
            pauseEnd = minOf(offset + rules.pauseMs, session.durationMs),
        )
    }

    fun lockAgain(): Session? = when (state) {
        is LockState.Paused -> session.copy(pauseEnd = Session.NONE)
        is LockState.Reserved -> session.copy(reservedAt = Session.NONE)
        is LockState.EndingEarly -> session.copy(earlyEnd = Session.NONE)
        is LockState.Locked -> null
    }
}
