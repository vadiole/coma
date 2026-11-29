package vadiole.brick

object Tuning {
    const val MIN_DURATION_MS = 60_000L
    const val HOUR_MS = 2 * 60_000L
    const val LONG_PAUSE_MS = 45_000L
    const val SHORT_PAUSE_MS = 30_000L
    const val EARLY_WAIT_MS = 30_000L
    val IDLE_WIDGET = IdleWidget.Clock
    val WIDGET_COLOUR = WidgetColour.Dynamic
    val CHIP = Chip.Plain
    const val END_NOTICE = true
}
