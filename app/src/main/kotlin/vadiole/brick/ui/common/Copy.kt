package vadiole.brick.ui.common

import android.content.Context
import vadiole.brick.R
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

    fun howToPause(context: Context): String = context.getString(R.string.start_how, formatDuration(context, Presets.HOLD_MS))

    fun footnote(context: Context, preset: Preset, durationMs: Long, pause: Pause.Available): String {
        if (hourly(preset, durationMs)) return context.getString(R.string.lock_hourly_ready, formatDuration(context, preset.rules.pauseMs))
        val total = pause.total
        val left = pause.left
        if (left == null || total == null || total < 2) return allowance(context, preset, durationMs)
        return counted(context, preset, left, total)
    }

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

    fun notificationText(context: Context, state: LockState.Locked, session: Session?): String = when (val pause = state.pause) {
        is Pause.Available -> context.getString(R.string.notification_available, formatDuration(context, pause.pauseMs))
        else -> unavailable(context, pause, session)
    }
}
