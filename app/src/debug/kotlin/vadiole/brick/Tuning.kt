package vadiole.brick

object Tuning {
    const val MIN_DURATION_MS = 60_000L
    const val HOUR_MS = 2 * 60_000L
    const val OPEN_PAUSE_MS = 45_000L
    const val HOURLY_PAUSE_MS = 30_000L
    const val THREE_PAUSE_MS = 40_000L
    val quickDurationsMs = listOf(1L, 5, 15, 30, 60, 120, 240, 480).map { it * 60_000L }
}
