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

    fun encode(list: List<Interruption>): String = list.joinToString(";") { "${it.at},${it.durationMs},${if (it.forceStopped) 1 else 0}" }

    fun decode(text: String?): List<Interruption> = text.orEmpty().split(';').mapNotNull { item ->
        val parts = item.split(',')
        val at = parts.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
        val duration = parts.getOrNull(1)?.toLongOrNull() ?: return@mapNotNull null
        Interruption(at, duration, parts.getOrNull(2) == "1")
    }
}
