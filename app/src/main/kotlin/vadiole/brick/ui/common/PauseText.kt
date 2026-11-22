package vadiole.brick.ui.common

import android.content.Context
import vadiole.brick.R
import vadiole.brick.session.Allowance
import vadiole.brick.session.Pause
import vadiole.brick.session.Preset
import vadiole.brick.session.Presets

private const val HOUR_MS = 3_600_000L

private fun windowName(context: Context, windowMs: Long): String =
    if (windowMs == HOUR_MS) context.getString(R.string.window_hour) else formatSpan(context, windowMs)

fun presetSummary(context: Context, preset: Preset): String {
    val rules = preset.rules
    val pause = formatSpan(context, rules.pauseMs)
    return when (val allowance = rules.allowance) {
        Allowance.Any -> context.getString(R.string.preset_summary_any, pause)
        is Allowance.PerWindow -> context.getString(R.string.preset_summary_window, pause, windowName(context, allowance.windowMs))
        is Allowance.Total -> context.resources.getQuantityString(R.plurals.preset_summary_total, allowance.count, allowance.count, pause)
        Allowance.None -> context.getString(R.string.preset_summary_none)
    }
}

fun presetRule(context: Context, preset: Preset, durationMs: Long, endText: String): String {
    val rules = preset.rules
    val hold = formatSpan(context, Presets.HOLD_MS)
    val pause = formatSpan(context, rules.pauseMs)
    return when (val allowance = rules.allowance) {
        Allowance.Any -> context.getString(R.string.start_rule_any, hold, pause)
        is Allowance.PerWindow -> {
            val count = rules.pauseCount(durationMs) ?: 0
            if (count <= 1) {
                context.getString(R.string.start_rule_window_single, hold, pause)
            } else {
                context.resources.getQuantityString(R.plurals.start_rule_window, count, windowName(context, allowance.windowMs), hold, pause, count)
            }
        }
        is Allowance.Total -> context.resources.getQuantityString(
            R.plurals.start_rule_total,
            allowance.count,
            allowance.count,
            hold,
            pause,
        )
        Allowance.None -> context.getString(R.string.start_rule_none, endText)
    }
}

fun pauseLine(context: Context, pause: Pause): String = when (pause) {
    is Pause.Available -> context.getString(R.string.lock_pause_available, formatDuration(context, pause.pauseMs))
    is Pause.NotYet -> context.getString(R.string.lock_next_pause, formatEnd(context, pause.at))
    Pause.NoneLeft -> context.getString(R.string.lock_no_pauses_left)
    Pause.NoPauses -> context.getString(R.string.lock_no_pauses)
}
