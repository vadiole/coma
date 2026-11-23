package vadiole.brick.session

object CrashGuard {
    const val WINDOW_MS = 10 * 60_000L
    const val LIMIT = 3

    fun recent(times: List<Long>, now: Long): List<Long> = times.filter { now - it in 0 until WINDOW_MS }

    fun record(times: List<Long>, now: Long): List<Long> = recent(times, now).takeLast(LIMIT - 1) + now

    fun tripped(times: List<Long>, now: Long): Boolean = recent(times, now).size >= LIMIT
}
