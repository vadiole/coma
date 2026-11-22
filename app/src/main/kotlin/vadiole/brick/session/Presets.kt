package vadiole.brick.session

import vadiole.brick.R
import vadiole.brick.Tuning

class Preset(val id: String, val name: Int, val rules: PresetRules)

object Presets {
    const val HOLD_MS = 3_000L

    val all = listOf(
        Preset("any", R.string.preset_any, PresetRules(Tuning.LONG_PAUSE_MS)),
        Preset("hourly", R.string.preset_hourly, PresetRules(Tuning.SHORT_PAUSE_MS, windowMs = Tuning.HOUR_MS)),
        Preset("three", R.string.preset_three, PresetRules(Tuning.SHORT_PAUSE_MS, windowMs = Tuning.HOUR_MS, cap = 3)),
        Preset("none", R.string.preset_none, PresetRules(0L, cap = 0)),
    )

    val default: Preset get() = all.first()

    fun find(id: String?): Preset? = all.firstOrNull { it.id == id }
}
