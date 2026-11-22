package vadiole.brick.session

import vadiole.brick.Tuning

sealed interface Allowance {
    data object Any : Allowance
    data class PerWindow(val windowMs: Long) : Allowance
    data class Total(val count: Int) : Allowance
    data object None : Allowance
}

class PresetRules(val pauseMs: Long, val allowance: Allowance) {
    fun pauseCount(durationMs: Long): Int? = when (allowance) {
        Allowance.Any -> null
        is Allowance.PerWindow -> ((durationMs + allowance.windowMs - 1) / allowance.windowMs).toInt()
        is Allowance.Total -> allowance.count
        Allowance.None -> 0
    }
}

class Clock(val wall: Long, val elapsed: Long, val bootCount: Int)

enum class EndReason { Time, Admin, Notifications, ScreenLock, Fault }

sealed interface Enforcement {
    data object Stay : Enforcement
    data object Lock : Enforcement
    class Begin(val session: Session) : Enforcement
}

sealed interface Pause {
    data class Available(val pauseMs: Long, val left: Int?, val total: Int?) : Pause
    data class NotYet(val at: Long, val inMs: Long) : Pause
    data object NoneLeft : Pause
    data object NoPauses : Pause
}

sealed interface LockState {
    data object Idle : LockState

    data class Finished(val endedAt: Long, val reason: EndReason) : LockState

    sealed interface Active : LockState {
        val endAt: Long
        val leftMs: Long
    }

    data class Locked(override val endAt: Long, override val leftMs: Long, val pause: Pause) : Active

    data class Reserved(override val endAt: Long, override val leftMs: Long, val pauseMs: Long, val lapsesInMs: Long) : Active

    data class Paused(override val endAt: Long, override val leftMs: Long, val pauseEndAt: Long, val pauseLeftMs: Long) : Active {
        val endsLock: Boolean get() = pauseLeftMs >= leftMs
    }
}

data class Session(
    val presetId: String,
    val durationMs: Long,
    val endWall: Long,
    val endElapsed: Long,
    val bootCount: Int,
    val remaining: Long,
    val usedPauses: Int = 0,
    val lastHold: Long = NONE,
    val reservedAt: Long = NONE,
    val pauseEnd: Long = NONE,
) {
    val isValid: Boolean
        get() = durationMs in 1..MAX_DURATION_MS && remaining in 0..durationMs && usedPauses >= 0 &&
            lastHold in NONE..durationMs && reservedAt in NONE..durationMs && pauseEnd in NONE..durationMs

    fun left(now: Clock): Long {
        val sameBoot = bootCount >= 0 && now.bootCount == bootCount
        return minOf(if (sameBoot) endElapsed - now.elapsed else endWall - now.wall, remaining)
    }

    fun endsAt(now: Clock): Long = now.wall + left(now)

    fun resolve(now: Clock, rules: PresetRules): Resolved? {
        val left = left(now)
        if (left <= 0) return null
        val offset = durationMs - left
        val pauseEnd = pauseEnd.takeIf { it > offset } ?: NONE
        val reservedAt = reservedAt.takeIf { pauseEnd == NONE && it != NONE && offset < it + RESERVATION_MS } ?: NONE
        val session = copy(
            endWall = now.wall + left,
            endElapsed = now.elapsed + left,
            bootCount = now.bootCount,
            remaining = left,
            reservedAt = reservedAt,
            pauseEnd = pauseEnd,
        )
        return Resolved(session, now, rules, left, offset)
    }

    companion object {
        const val NONE = -1L
        const val RESERVATION_MS = 60_000L
        const val MAX_DURATION_MS = 24 * 60 * 60_000L

        fun start(now: Clock, durationMs: Long, presetId: String, minDurationMs: Long = Tuning.MIN_DURATION_MS): Session? {
            if (durationMs !in minDurationMs..MAX_DURATION_MS) return null
            return Session(
                presetId = presetId,
                durationMs = durationMs,
                endWall = now.wall + durationMs,
                endElapsed = now.elapsed + durationMs,
                bootCount = now.bootCount,
                remaining = durationMs,
            )
        }
    }
}

class Resolved(val session: Session, now: Clock, private val rules: PresetRules, val left: Long, val offset: Long) {
    val state: LockState.Active
    val nextChangeMs: Long

    init {
        val endAt = now.wall + left
        when {
            session.pauseEnd != Session.NONE -> {
                val pauseLeft = session.pauseEnd - offset
                state = LockState.Paused(endAt, left, now.wall + pauseLeft, pauseLeft)
                nextChangeMs = pauseLeft
            }
            session.reservedAt != Session.NONE -> {
                val lapsesIn = session.reservedAt + Session.RESERVATION_MS - offset
                state = LockState.Reserved(endAt, left, available(), lapsesIn)
                nextChangeMs = minOf(lapsesIn, left)
            }
            else -> {
                val pause = pause(now)
                state = LockState.Locked(endAt, left, pause)
                nextChangeMs = if (pause is Pause.NotYet) minOf(pause.inMs, left) else left
            }
        }
    }

    private fun pause(now: Clock): Pause = when (val allowance = rules.allowance) {
        Allowance.Any -> Pause.Available(available(), null, null)
        Allowance.None -> Pause.NoPauses
        is Allowance.Total -> if (session.usedPauses < allowance.count) {
            Pause.Available(available(), allowance.count - session.usedPauses, allowance.count)
        } else {
            Pause.NoneLeft
        }
        is Allowance.PerWindow -> {
            val window = offset / allowance.windowMs
            if (session.lastHold == Session.NONE || session.lastHold / allowance.windowMs < window) {
                Pause.Available(available(), null, null)
            } else {
                val next = (window + 1) * allowance.windowMs
                if (next >= session.durationMs) Pause.NoneLeft else Pause.NotYet(now.wall + next - offset, next - offset)
            }
        }
    }

    private fun available() = minOf(rules.pauseMs, left)

    fun unlocked(present: Boolean): Enforcement = when (state) {
        is LockState.Paused -> Enforcement.Stay
        is LockState.Reserved -> if (present) Enforcement.Begin(begin()!!) else Enforcement.Lock
        is LockState.Locked -> Enforcement.Lock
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
        is LockState.Locked -> null
    }
}
