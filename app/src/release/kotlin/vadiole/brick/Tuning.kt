package vadiole.brick

object Tuning {
    const val MIN_DURATION_MS = 5 * 60_000L
    const val HOUR_MS = 60 * 60_000L
    const val LONG_PAUSE_MS = 5 * 60_000L
    const val SHORT_PAUSE_MS = 60_000L
    const val EARLY_WAIT_MS = 5 * 60_000L
    val IDLE_WIDGET = IdleWidget.Clock
    val WIDGET_COLOUR = WidgetColour.Dynamic
    val CHIP = Chip.Plain
    const val END_NOTICE = true
}
