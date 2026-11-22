package vadiole.brick

object Tuning {
    const val MIN_DURATION_MS = 5 * 60_000L
    const val HOUR_MS = 60 * 60_000L
    const val LONG_PAUSE_MS = 5 * 60_000L
    const val SHORT_PAUSE_MS = 60_000L
    val quickDurationsMs = listOf(15L, 30, 60, 120, 240, 480).map { it * 60_000L }
}
