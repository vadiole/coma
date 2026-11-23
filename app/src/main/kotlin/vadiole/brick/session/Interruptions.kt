package vadiole.brick.session

class Exit(val at: Long, val summary: String?)

data class Interruption(val at: Long, val durationMs: Long, val forceStopped: Boolean)

object Interruptions {
    const val MIN_GAP_MS = 60_000L

    fun summary(sessionId: Long): String = "lock:$sessionId"

    fun find(exits: List<Exit>, seenUntil: Long, sessionId: Long, endWall: Long, restartedAt: Long, forceStopped: Boolean): Interruption? {
        val exit = exits.filter { it.at > seenUntil && it.summary == summary(sessionId) }.maxByOrNull { it.at } ?: return null
        val gap = (minOf(restartedAt, endWall) - exit.at).coerceAtLeast(0)
        return if (forceStopped || gap >= MIN_GAP_MS) Interruption(exit.at, gap, forceStopped) else null
    }

}
