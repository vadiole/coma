package vadiole.brick.ui.common

import android.content.Context
import vadiole.brick.R
import vadiole.brick.session.EndReason
import vadiole.brick.session.Interruption
import vadiole.brick.session.LockState
import vadiole.brick.session.Pause
import vadiole.brick.session.Preset
import vadiole.brick.session.Presets
import vadiole.brick.session.Session

object Copy {
    private const val MINUTE_MS = 60_000L

    fun appName(context: Context): String = context.getString(R.string.app_name)

    fun allowance(context: Context, preset: Preset, durationMs: Long): String {
        val rules = preset.rules.at(durationMs)
        val pause = formatDuration(context, rules.pauseMs)
        val count = rules.pauseCount(durationMs)
        return when {
            !rules.hasPauses -> context.getString(R.string.allowance_none)
            count == null -> context.getString(R.string.allowance_any, pause)
            rules.windowMs == null -> context.resources.getQuantityString(R.plurals.allowance_total, count, count, pause)
            else -> context.resources.getQuantityString(R.plurals.allowance_hourly, count, count, pause)
        }
    }

    fun allowanceExtras(context: Context, preset: Preset, durationMs: Long): List<String> {
        val base = preset.rules
        val rules = base.at(durationMs)
        val floor = base.floor
        return when {
            rules.windowMs != null && rules.cap == null -> listOf(context.getString(R.string.start_carry))
            base.windowMs != null && rules.windowMs == null && floor != null -> listOf(context.getString(R.string.start_floor, floor))
            else -> emptyList()
        }
    }

    fun allowanceParagraph(context: Context, preset: Preset, durationMs: Long): String =
        (listOf(allowance(context, preset, durationMs)) + allowanceExtras(context, preset, durationMs)).joinToString(" ")

    fun afterLock(context: Context, interruptions: List<Interruption>, finished: LockState.Finished?, onStart: Boolean, now: Long = System.currentTimeMillis()): String? {
        val name = appName(context)
        val today = interruptions.filter { it.at <= now && !isLaterDay(now, it.at) }
        val lines = today.map {
            val at = formatEnd(context, it.at, now)
            if (it.forceStopped) {
                context.getString(R.string.after_lock_force_stopped, name, at)
            } else {
                val minutes = ((it.durationMs + 30_000L) / 60_000L).coerceAtLeast(1L)
                context.getString(R.string.after_lock_stopped, name, at, formatDuration(context, minutes * 60_000L))
            }
        }
        val early = finished?.takeIf { it.early && it.endedAt <= now && !isLaterDay(now, it.endedAt) }
        val cause = early?.takeIf { it.reason != EndReason.Stopped || today.none { stop -> stop.forceStopped } }?.let { endCause(context, it.reason) }
        val lead = if (onStart && early != null) context.getString(R.string.start_ended_early, formatEnd(context, early.endedAt, now)) else null
        return listOfNotNull(lead, cause).plus(lines).takeIf { it.isNotEmpty() }?.joinToString(" ")
    }

    fun endCause(context: Context, reason: EndReason): String = when (reason) {
        EndReason.Fault, EndReason.Time -> context.getString(R.string.end_fault, appName(context))
        EndReason.ScreenLock -> context.getString(R.string.end_screen_lock)
        EndReason.Admin -> context.getString(R.string.end_admin)
        EndReason.Notifications -> context.getString(R.string.end_notifications)
        EndReason.Restricted -> context.getString(R.string.end_restricted)
        EndReason.Stopped -> context.getString(R.string.end_stopped, appName(context))
        EndReason.Early -> context.getString(R.string.end_early)
    }

    fun howToPause(context: Context): String = context.getString(R.string.start_how, formatDuration(context, Presets.HOLD_MS))

    fun footnote(context: Context, preset: Preset, durationMs: Long, pause: Pause.Available): String {
        if (hourly(preset, durationMs)) return context.getString(R.string.lock_hourly_ready, formatDuration(context, preset.rules.pauseMs))
        val left = counted(preset, durationMs, pause) ?: return allowance(context, preset, durationMs)
        return counted(context, preset, left, pause.total ?: left)
    }

    private fun counted(preset: Preset, durationMs: Long, pause: Pause.Available): Int? =
        pause.left.takeIf { !hourly(preset, durationMs) && (pause.total ?: 0) >= 2 }

    fun footnotes(context: Context, preset: Preset, durationMs: Long): List<String> {
        if (hourly(preset, durationMs)) return listOf(context.getString(R.string.lock_hourly_ready, formatDuration(context, preset.rules.pauseMs)))
        val rules = preset.rules.at(durationMs)
        val total = rules.pauseCount(durationMs)
        if (total == null || total < 2 || rules.cap == null) return listOf(allowance(context, preset, durationMs))
        return (0..total).map { counted(context, preset, it, total) }
    }

    private fun hourly(preset: Preset, durationMs: Long): Boolean = preset.rules.at(durationMs).let { it.cap == null && it.windowMs != null }

    private fun counted(context: Context, preset: Preset, left: Int, total: Int): String =
        context.resources.getQuantityString(R.plurals.lock_left_count, total, left, total) + " " +
            context.getString(R.string.lock_rule_each, formatDuration(context, preset.rules.pauseMs))

    fun unavailable(context: Context, pause: Pause, session: Session?): String = when (pause) {
        is Pause.Available -> ""
        is Pause.NotYet -> formatAt(context, (pause.at + MINUTE_MS - 1) / MINUTE_MS * MINUTE_MS, R.string.lock_next_pause, R.string.lock_next_pause_tomorrow)
        Pause.NoneLeft -> {
            val rules = session?.let { Presets.find(it.presetId)?.rules?.at(it.durationMs) }
            val total = if (session != null && rules?.cap != null) rules.pauseCount(session.durationMs) else null
            if (session != null && total != null && session.usedPauses >= total) {
                context.resources.getQuantityString(R.plurals.lock_all_used, total, total)
            } else {
                context.getString(R.string.lock_no_pauses_left)
            }
        }
        Pause.NoPauses -> context.getString(R.string.lock_no_pauses)
    }

    fun notificationTexts(context: Context, state: LockState.Locked, session: Session?): Pair<String, String> {
        val pause = state.pause
        val preset = session?.let { Presets.find(it.presetId) }
        if (pause is Pause.NoneLeft || pause is Pause.NoPauses || preset == null) {
            val line = unavailable(context, pause, session)
            return line to line
        }
        val rules = preset.rules.at(session.durationMs)
        val total = rules.pauseCount(session.durationMs)
        val rest = when {
            hourly(preset, session.durationMs) -> context.getString(
                if (pause is Pause.Available) R.string.lock_hourly_ready else R.string.notification_hourly_rule,
                formatDuration(context, preset.rules.pauseMs),
            )
            total != null && total >= 2 -> {
                val left = (pause as? Pause.Available)?.left ?: (total - session.usedPauses).coerceAtLeast(0)
                counted(context, preset, left, total)
            }
            else -> allowance(context, preset, session.durationMs)
        }
        return if (pause is Pause.Available) {
            val hold = formatDuration(context, Presets.HOLD_MS)
            context.getString(R.string.notification_hold, hold) to context.getString(R.string.notification_hold_expanded, hold) + " " + rest
        } else {
            val line = unavailable(context, pause, session)
            line to context.getString(R.string.notification_sentence, line) + " " + rest
        }
    }
}
