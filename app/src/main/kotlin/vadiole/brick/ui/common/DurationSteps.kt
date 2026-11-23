package vadiole.brick.ui.common

object DurationSteps {
    const val MIN = 5
    const val MAX = 1440
    val stops = intArrayOf(15, 30, 60, 120, 240, 480, 1440)

    fun clamp(value: Int): Int = value.coerceIn(MIN, MAX)

    fun accessibleStep(value: Int, direction: Int): Int {
        val step = if (direction > 0) {
            when {
                value < 60 -> 5
                value < 240 -> 15
                else -> 60
            }
        } else {
            when {
                value <= 60 -> 5
                value <= 240 -> 15
                else -> 60
            }
        }
        val next = if (direction > 0) (value / step + 1) * step else ((value + step - 1) / step - 1) * step
        return clamp(next)
    }

    fun nearest(minutes: Float): Int = clamp(((minutes / 5f) + 0.5f).toInt() * 5)
}
