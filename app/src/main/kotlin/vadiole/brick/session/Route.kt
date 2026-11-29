package vadiole.brick.session

import java.time.Instant
import java.time.ZoneId

sealed interface LockPlan {
    fun durationAt(wall: Long, zone: ZoneId): Long

    fun encode(): String

    data class For(val durationMs: Long) : LockPlan {
        override fun durationAt(wall: Long, zone: ZoneId): Long = durationMs

        override fun encode(): String = "for:$durationMs"
    }

    data class Until(val minuteOfDay: Int) : LockPlan {
        init {
            require(minuteOfDay in 0 until MINUTES_PER_DAY)
        }

        val hour: Int get() = minuteOfDay / 60
        val minute: Int get() = minuteOfDay % 60

        override fun durationAt(wall: Long, zone: ZoneId): Long {
            val now = Instant.ofEpochMilli(wall).atZone(zone)
            val today = now.toLocalDate().atTime(hour, minute).atZone(zone)
            val target = if (today.isAfter(now)) today else now.toLocalDate().plusDays(1).atTime(hour, minute).atZone(zone)
            return (target.toInstant().toEpochMilli() - wall).coerceAtMost(Session.MAX_DURATION_MS)
        }

        override fun encode(): String = "until:$minuteOfDay"
    }

    companion object {
        const val MINUTES_PER_DAY = 24 * 60

        fun decode(text: String?): LockPlan? {
            val (kind, value) = text?.split(':')?.takeIf { it.size == 2 } ?: return null
            return when (kind) {
                "for" -> value.toLongOrNull()?.takeIf { it in 1..Session.MAX_DURATION_MS }?.let(::For)
                "until" -> value.toIntOrNull()?.takeIf { it in 0 until MINUTES_PER_DAY }?.let(::Until)
                else -> null
            }
        }
    }
}

object UndoWindow {
    const val SHORT_MS = 5_000L
    const val LONG_MS = 10_000L
    const val LONG_LOCK_MS = 8 * 60 * 60_000L

    fun windowMs(durationMs: Long, preset: Preset): Long =
        if (!preset.rules.hasPauses || durationMs >= LONG_LOCK_MS) LONG_MS else SHORT_MS
}

class Pending(val plan: LockPlan, val preset: Preset, val durationMs: Long, val endAt: Long, val armedAt: Long, val windowMs: Long) {
    val elapsesAt: Long get() = armedAt + windowMs

    fun leftMs(elapsed: Long): Long = (elapsesAt - elapsed).coerceAtLeast(0)

    fun isStale(elapsed: Long): Boolean = elapsed - elapsesAt > STALE_MS

    companion object {
        const val STALE_MS = 10_000L
    }
}

data class Gain(val fromMs: Long, val deltaMs: Long) {
    val toMs: Long get() = fromMs + deltaMs
}

data class Totals(val totalMs: Long, val lockCount: Int, val gain: Gain?) {
    fun credit(keptMs: Long): Totals {
        val from = gain?.fromMs ?: totalMs
        val total = totalMs + keptMs.coerceAtLeast(0)
        return Totals(total, lockCount + 1, Gain(from, total - from).takeIf { it.deltaMs > 0 })
    }
}

sealed interface StartCard {
    data class Ended(val finished: LockState.Finished) : StartCard

    data class Stopped(val interruptions: List<Interruption>) : StartCard

    data class Offer(val again: Boolean = false) : StartCard

    companion object {
        const val OFFER_AGAIN_AFTER = 5

        fun pick(finished: LockState.Finished?, interruptions: List<Interruption>, offerDue: Boolean, offerAgain: Boolean = false): StartCard? = when {
            finished != null && finished.kind == EndKind.Interrupted -> Ended(finished)
            interruptions.isNotEmpty() -> Stopped(interruptions)
            offerDue -> Offer(offerAgain)
            else -> null
        }

        fun offerDue(lockCount: Int, offerDone: Boolean, fullScreenTimer: Boolean, dismissedAt: Int = -1): Boolean =
            lockCount > 0 && !offerDone && !fullScreenTimer && (dismissedAt < 0 || lockCount - dismissedAt >= OFFER_AGAIN_AFTER)
    }
}

data class StartInfo(
    val totalMs: Long,
    val lockCount: Int,
    val gain: Gain?,
    val card: StartCard?,
    val setup: List<Requirement>,
    val durationMs: Long,
    val preset: Preset,
    val strict: Boolean,
    val fullScreenTimer: Boolean,
) {
    val firstLock: Boolean get() = lockCount == 0 && gain == null
}

sealed interface Route {
    data object Welcome : Route

    data class Start(val info: StartInfo) : Route

    data class Undo(val pending: Pending) : Route

    data class Lock(val state: LockState.Active) : Route

    data class Ended(val finished: LockState.Finished) : Route

    val showsLock: Boolean get() = this is Lock || this is Ended

    companion object {
        fun of(state: LockState, pending: Pending?, welcomed: Boolean, start: () -> StartInfo): Route = when {
            state is LockState.Active -> Lock(state)
            state is LockState.Finished && state.needsDone -> Ended(state)
            pending != null -> Undo(pending)
            !welcomed -> Welcome
            else -> Start(start())
        }
    }
}
