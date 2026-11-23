package vadiole.brick.widget

import java.time.Instant
import java.time.ZoneId
import java.util.Locale

object IdleClock {
    private const val MINUTE_S = 60
    private const val DAY_MIN = 24 * 60
    private const val HALF_DAY_MIN = 12 * 60

    fun zoneId(now: Long, durationMs: Long, zone: ZoneId): String {
        val offsetS = zone.rules.getOffset(Instant.ofEpochMilli(now + durationMs)).totalSeconds
        val total = Math.floorDiv(offsetS, MINUTE_S) + Math.floorDiv(durationMs, 60_000L).toInt()
        val wrapped = Math.floorMod(total + HALF_DAY_MIN, DAY_MIN) - HALF_DAY_MIN
        val sign = if (wrapped < 0) '-' else '+'
        val abs = kotlin.math.abs(wrapped)
        return String.format(Locale.ROOT, "GMT%c%02d:%02d", sign, abs / 60, abs % 60)
    }

    fun isTomorrow(now: Long, durationMs: Long, zone: ZoneId): Boolean =
        Instant.ofEpochMilli(now + durationMs).atZone(zone).toLocalDate().isAfter(Instant.ofEpochMilli(now).atZone(zone).toLocalDate())

    fun nextRefresh(now: Long, durationMs: Long, zone: ZoneId): Long {
        val midnight = Instant.ofEpochMilli(now).atZone(zone).toLocalDate().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val candidates = mutableListOf(midnight, midnight - durationMs)
        val horizon = Instant.ofEpochMilli(now + durationMs)
        zone.rules.nextTransition(horizon)?.let { candidates += it.instant.toEpochMilli() - durationMs }
        if (midnight - durationMs <= now) {
            val nextMidnight = Instant.ofEpochMilli(midnight).atZone(zone).toLocalDate().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            candidates += nextMidnight - durationMs
        }
        return candidates.filter { it > now }.min()
    }
}
