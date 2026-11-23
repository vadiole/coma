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
        val rules = preset.rules
        val res = context.resources
        val pause = formatDuration(context, rules.pauseMs)
        val windows = rules.windows(durationMs)
        val count = rules.pauseCount(durationMs)
        return when {
            !rules.hasPauses -> context.getString(R.string.allowance_none)
            windows == null || count == null -> context.getString(R.string.allowance_any, pause)
            count == 1 -> context.getString(R.string.allowance_single, pause)
            count < windows -> res.getQuantityString(R.plurals.allowance_capped, count, count, pause)
            else -> res.getQuantityString(R.plurals.allowance_hourly, count, count, pause)
        }
    }

    fun allowanceExtras(context: Context, preset: Preset, durationMs: Long): List<String> {
        val rules = preset.rules
        val windows = rules.windows(durationMs) ?: return emptyList()
        val cap = rules.cap
        if (cap == 0) return emptyList()
        val lines = ArrayList<String>(2)
        if (cap == null || windows <= cap) {
            if (windows > 1) lines += context.getString(R.string.start_carry)
        }
        if (cap != null && windows <= cap) {
            lines += context.resources.getQuantityString(R.plurals.start_cap, cap, cap, cap)
        }
        return lines
    }

    fun allowanceParagraph(context: Context, preset: Preset, durationMs: Long): String =
        (listOf(allowance(context, preset, durationMs)) + allowanceExtras(context, preset, durationMs)).joinToString(" ")

    fun howToPause(context: Context): String = context.getString(R.string.start_how, formatDuration(context, Presets.HOLD_MS))

    fun footnote(context: Context, preset: Preset, durationMs: Long, pause: Pause.Available): String {
        if (hourly(preset, durationMs)) return context.getString(R.string.lock_hourly_ready, formatDuration(context, preset.rules.pauseMs))
        val total = pause.total
        val left = pause.left
        if (left == null || total == null || total < 2) return allowance(context, preset, durationMs)
        return counted(context, preset, durationMs, left, total)
    }

    fun footnotes(context: Context, preset: Preset, durationMs: Long): List<String> {
        if (hourly(preset, durationMs)) return listOf(context.getString(R.string.lock_hourly_ready, formatDuration(context, preset.rules.pauseMs)))
        val total = preset.rules.pauseCount(durationMs)
        if (total == null || total < 2 || preset.rules.cap == null) return listOf(allowance(context, preset, durationMs))
        return (0..total).map { counted(context, preset, durationMs, it, total) }
    }

    private fun hourly(preset: Preset, durationMs: Long): Boolean = preset.rules.cap == null && (preset.rules.windows(durationMs) ?: 1) > 1

    private fun counted(context: Context, preset: Preset, durationMs: Long, left: Int, total: Int): String {
        val pause = formatDuration(context, preset.rules.pauseMs)
        val windows = preset.rules.windows(durationMs)
        val rule = if (windows != null && total < windows) R.string.lock_rule_capped else R.string.lock_rule_hourly
        return context.resources.getQuantityString(R.plurals.lock_left_count, total, left, total) + " " + context.getString(rule, pause)
    }

    fun unavailable(context: Context, pause: Pause, session: Session?): String = when (pause) {
        is Pause.Available -> ""
        is Pause.NotYet -> formatAt(context, pause.at, R.string.lock_next_pause, R.string.lock_next_pause_tomorrow)
        Pause.NoneLeft -> {
            val rules = session?.let { Presets.find(it.presetId)?.rules }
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
