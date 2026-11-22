package vadiole.brick.session

import vadiole.brick.R
import vadiole.brick.Tuning

class Preset(val id: String, val name: Int, val rules: PresetRules)

object Presets {
    const val HOLD_MS = 3_000L

    val all = listOf(
        Preset("open", R.string.preset_open, PresetRules(Tuning.OPEN_PAUSE_MS, Allowance.Any)),
        Preset("hourly", R.string.preset_hourly, PresetRules(Tuning.HOURLY_PAUSE_MS, Allowance.PerWindow(Tuning.HOUR_MS))),
        Preset("three", R.string.preset_three, PresetRules(Tuning.THREE_PAUSE_MS, Allowance.Total(3))),
        Preset("sealed", R.string.preset_sealed, PresetRules(0L, Allowance.None)),
    )

    val default: Preset get() = all.first()

    fun find(id: String?): Preset? = all.firstOrNull { it.id == id }
}
