package vadiole.brick.ui.common

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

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

    fun nearest(minutes: Float): Int = clamp((minutes / 5f).roundToInt() * 5)

    fun flingStep(speed: Float): Int = when {
        speed < 1500f -> 5
        speed < 3000f -> 15
        else -> 60
    }

    fun landing(projected: Float, step: Int, from: Float, direction: Int): Int {
        var snapped = (projected / step).roundToInt() * step
        if ((snapped - from) * direction < 2.5f) {
            snapped = if (direction > 0) (floor(from / step).toInt() + 1) * step else (ceil(from / step).toInt() - 1) * step
        }
        return clamp(snapped)
    }
}
