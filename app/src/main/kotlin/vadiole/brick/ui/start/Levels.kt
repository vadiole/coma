package vadiole.brick.ui.start

import android.content.Context
import vadiole.brick.R
import vadiole.brick.session.Preset
import vadiole.brick.ui.common.formatDuration

object Levels {
    fun rule(context: Context, preset: Preset): String {
        val rules = preset.rules
        val pause = formatDuration(context, rules.pauseMs)
        return when {
            !rules.hasPauses -> context.getString(R.string.level_none)
            rules.windowMs != null -> context.getString(R.string.level_hourly, pause)
            rules.cap != null -> context.getString(R.string.level_three, pause)
            else -> context.getString(R.string.level_any, pause)
        }
    }

    fun line(context: Context, preset: Preset, strict: Boolean): String {
        val rule = rule(context, preset)
        return when {
            strict -> context.getString(R.string.start_line_strict, rule)
            !preset.rules.hasPauses -> context.getString(R.string.start_line_calls, rule)
            else -> context.getString(R.string.start_line, rule)
        }
    }
}
