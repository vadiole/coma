package vadiole.brick.ui.common

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

object RollerMotion {
    const val MINUTES_PER_DP = 5f / 16f
    const val GAIN_FROM = 600f
    const val GAIN_POWER = 1f
    const val GAIN_MAX = 12f
    const val FRICTION_S = 0.3f
    const val ZOOM_S = 0.09f
    const val FLING_MIN = 250f
    const val REST = 20f
    private const val STEP_S = 0.004f
    private val DECAY = exp(-STEP_S / FRICTION_S)
    private val ZOOM_BLEND = 1f - exp(-STEP_S / ZOOM_S)

    fun gain(speed: Float): Float = (speed / GAIN_FROM).pow(GAIN_POWER).coerceIn(1f, GAIN_MAX)

    fun travel(speed: Float): Float {
        val cap = GAIN_FROM * GAIN_MAX.pow(1f / GAIN_POWER)
        val n = GAIN_POWER + 1f
        val area = if (speed <= GAIN_FROM) {
            speed
        } else {
            val s = min(speed, cap)
            GAIN_FROM + GAIN_FROM / n * ((s / GAIN_FROM).pow(n) - 1f) + max(0f, speed - cap) * GAIN_MAX
        }
        return area * MINUTES_PER_DP * FRICTION_S
    }

    fun quantum(speed: Float): Int {
        val gain = gain(speed)
        return when {
            gain < 1.5f -> 5
            gain < 3f -> 15
            else -> 60
        }
    }

    fun target(value: Float, velocity: Float): Int {
        val direction = if (velocity > 0f) 1 else -1
        val speed = abs(velocity)
        val q = quantum(speed)
        val projected = value + direction * travel(speed)
        var snapped = (projected / q).roundToInt() * q
        if ((snapped - value) * direction < 2.5f) {
            snapped = if (direction > 0) (floor(value / q).toInt() + 1) * q else (ceil(value / q).toInt() - 1) * q
        }
        return DurationSteps.clamp(snapped)
    }

    fun shown(value: Float, q: Int, direction: Int, from: Int): Int {
        val shown = when {
            direction > 0 -> max(from, floor((value + 2.5f) / q).toInt() * q)
            direction < 0 -> min(from, ceil((value - 2.5f) / q).toInt() * q)
            else -> nearest(value)
        }
        return DurationSteps.clamp(shown)
    }

    fun nearest(value: Float): Int = DurationSteps.clamp((value / 5f).roundToInt() * 5)

    class Fling(private val start: Float, velocity: Float) {
        val direction = if (velocity > 0f) 1 else -1
        val target = target(start, velocity)
        var speed = abs(velocity)
            private set
        private val launch = speed
        private var zoom = 1f
        private var covered = 0f
        private var carry = 0f
        private val total: Float

        init {
            var s = speed
            var z = zoom
            var sum = 0f
            while (s > REST) {
                s *= DECAY
                z += (gain(s) - z) * ZOOM_BLEND
                sum += s * z * STEP_S
            }
            total = sum
        }

        val finished: Boolean get() = speed <= REST

        val glide: Float = FRICTION_S * max(0f, launch - REST)

        val progress: Float get() = if (launch <= REST) 1f else ((launch - speed) / (launch - REST)).coerceIn(0f, 1f)

        val value: Float
            get() = if (finished || total <= 0f) target.toFloat() else start + (target - start) * min(1f, covered / total)

        fun advance(seconds: Float) {
            carry += seconds
            while (carry >= STEP_S && speed > REST) {
                carry -= STEP_S
                speed *= DECAY
                zoom += (gain(speed) - zoom) * ZOOM_BLEND
                covered += speed * zoom * STEP_S
            }
        }
    }
}
