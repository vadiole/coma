package vadiole.brick

object Tuning {
    const val MIN_DURATION_MS = 5 * 60_000L
    const val HOUR_MS = 60 * 60_000L
    const val LONG_PAUSE_MS = 5 * 60_000L
    const val SHORT_PAUSE_MS = 60_000L
    const val ROLLER_COARSE_UP = 600f
    const val ROLLER_COARSE_DOWN = 300f
    const val ROLLER_FAST_UP = 2800f
    const val ROLLER_FAST_DOWN = 1800f
    const val ROLLER_REST_MS = 80L
    const val ROLLER_FINE_STEPS = 3
    const val ROLLER_FLING_MIN = 600f
    const val ROLLER_PROJECTION = 0.06f
    const val ROLLER_RUBBER = 0.15f
    const val ROLLER_SPRING_STIFFNESS = 600f
    val IDLE_WIDGET = IdleWidget.Clock
    val WIDGET_COLOUR = WidgetColour.Dynamic
    val CHIP = Chip.Plain
    const val END_NOTICE = true
}
