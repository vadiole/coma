package vadiole.brick.ui.common

import android.content.Context
import vadiole.brick.R
import vadiole.brick.session.Interruption
import vadiole.brick.session.LockState
import vadiole.brick.session.Pause
import vadiole.brick.session.Preset
import vadiole.brick.session.Presets
import vadiole.brick.session.Session

object Copy {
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

    fun afterLock(context: Context, interruptions: List<Interruption>, now: Long = System.currentTimeMillis()): String? {
        val name = appName(context)
        val today = interruptions.filter { it.at <= now && !isLaterDay(now, it.at) }
        if (today.isEmpty()) return null
        return today.joinToString(" ") {
            val at = formatEnd(context, it.at, now)
            if (it.forceStopped) {
                context.getString(R.string.after_lock_force_stopped, name, at)
            } else {
                val minutes = ((it.durationMs + 30_000L) / 60_000L).coerceAtLeast(1L)
                context.getString(R.string.after_lock_stopped, name, at, formatDuration(context, minutes * 60_000L))
            }
        }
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
        is Pause.NotYet -> formatAt(context, pause.at, R.string.lock_next_pause, R.string.lock_next_pause_tomorrow)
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

    fun notificationText(context: Context, state: LockState.Locked, session: Session?): String {
        val pause = state.pause
        val preset = session?.let { Presets.find(it.presetId) }
        val left = if (pause is Pause.Available && preset != null) counted(preset, session.durationMs, pause) else null
        val rest = when {
            pause !is Pause.Available -> unavailable(context, pause, session)
            left != null -> context.resources.getQuantityString(R.plurals.notification_available_left, left, left, formatDuration(context, pause.pauseMs))
            else -> context.getString(R.string.notification_available, formatDuration(context, pause.pauseMs))
        }
        return context.getString(R.string.notification_until, formatEnd(context, state.endAt), rest)
    }
}
