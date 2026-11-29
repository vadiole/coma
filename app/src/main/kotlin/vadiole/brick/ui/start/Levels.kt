package vadiole.brick.ui.start

import android.content.Context
import vadiole.brick.R
import vadiole.brick.session.Preset
import vadiole.brick.ui.common.say
import vadiole.brick.ui.common.sayDuration

object Levels {
    fun rule(context: Context, preset: Preset): CharSequence {
        val rules = preset.rules
        val pause = sayDuration(context, rules.pauseMs)
        return when {
            !rules.hasPauses -> context.getString(R.string.no_emergency_pause)
            rules.windowMs != null -> context.say(R.string.level_hourly, pause)
            rules.cap != null -> context.say(R.string.level_three, pause)
            else -> context.say(R.string.level_any, pause)
        }
    }

    fun line(context: Context, preset: Preset, strict: Boolean): CharSequence {
        val rule = rule(context, preset)
        return when {
            strict -> context.say(R.string.start_line_strict, rule)
            !preset.rules.hasPauses -> context.say(R.string.start_line_calls, rule)
            else -> context.say(R.string.start_line, rule)
        }
    }
}
