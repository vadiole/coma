package vadiole.brick.ui.common

import kotlin.math.abs

enum class Tier(val step: Int, val labelGrid: Int, val minLanding: Int) {
    Fine(5, 15, 5),
    Coarse(15, 60, 30),
    Fast(60, 240, 120),
    ;

    val lower: Tier get() = entries[maxOf(0, ordinal - 1)]
}

object DurationSteps {
    const val MIN = 5
    const val MAX = 1440
    const val FLING_REACH = 2
    val stops = intArrayOf(15, 30, 60, 120, 240, 480, 1440)
    private val fastStops = intArrayOf(120, 240, 480, 1440)

    fun isStop(value: Int): Boolean = value in stops

    fun clamp(value: Int): Int = value.coerceIn(MIN, MAX)

    fun land(value: Int, tier: Tier, direction: Int): Int {
        val step = tier.step
        val next = if (direction > 0) (value / step + 1) * step else ((value + step - 1) / step - 1) * step
        return clamp(next)
    }

    fun gate(value: Int, tier: Tier, direction: Int): Tier {
        var current = tier
        while (current != Tier.Fine && land(value, current, direction) < current.minLanding) current = current.lower
        return current
    }

    fun next(value: Int, tier: Tier, direction: Int): Int = land(value, gate(value, tier, direction), direction)

    fun isLabelled(value: Int, tier: Tier): Boolean = value % tier.labelGrid == 0

    fun walk(value: Int, tier: Tier, direction: Int, steps: Int): Int {
        var current = value
        repeat(steps) {
            val next = next(current, tier, direction)
            if (next == current) return current
            current = next
        }
        return current
    }

    fun coarseTarget(value: Int, direction: Int, steps: Int): Int {
        val projected = walk(value, Tier.Coarse, direction, steps)
        val magnet = stops
            .filter { (it - value) * direction > 0 && abs(it - projected) <= Tier.Coarse.step }
            .minByOrNull { abs(it - projected) }
        if (magnet != null) return magnet
        if (projected <= 60 || projected % 60 == 0) return projected
        val below = projected / 60 * 60
        val above = below + 60
        val nearer = when {
            projected - below < above - projected -> below
            projected - below > above - projected -> above
            direction > 0 -> above
            else -> below
        }
        return if ((nearer - value) * direction > 0) nearer else if (direction > 0) above else below
    }

    fun fastTarget(value: Int, direction: Int, steps: Int): Int? {
        val projected = walk(value, Tier.Fast, direction, steps)
        return fastStops
            .filter { (it - value) * direction > 0 }
            .minWithOrNull(compareBy<Int> { abs(it - projected) }.thenBy { abs(it - value) })
    }

    fun reach(start: Int, direction: Int): Int {
        val ahead = stops.filter { (it - start) * direction > 0 }
        val ordered = if (direction > 0) ahead else ahead.reversed()
        return ordered.getOrNull(FLING_REACH - 1) ?: if (direction > 0) MAX else MIN
    }

    fun capped(target: Int, start: Int, direction: Int): Int {
        val limit = reach(start, direction)
        return if ((target - limit) * direction > 0) limit else target
    }

    fun stopAhead(value: Int, direction: Int): Int? = (if (direction > 0) stops.asList() else stops.reversed()).firstOrNull { (it - value) * direction >= 0 }

    fun path(from: Int, to: Int, tier: Tier): Pair<IntArray, Array<Tier>> {
        val values = ArrayList<Int>()
        val tiers = ArrayList<Tier>()
        values += from
        tiers += tier
        val direction = if (to > from) 1 else -1
        var current = from
        while (current != to) {
            var used = gate(current, tier, direction)
            var next = land(current, used, direction)
            while ((next - to) * direction > 0 && used != Tier.Fine) {
                used = used.lower
                next = land(current, used, direction)
            }
            if (next == current) break
            current = next
            values += current
            tiers += used
        }
        return values.toIntArray() to tiers.toTypedArray()
    }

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
