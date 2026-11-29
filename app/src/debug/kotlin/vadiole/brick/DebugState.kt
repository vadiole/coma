package vadiole.brick

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import vadiole.brick.session.Clock
import vadiole.brick.session.EndReason
import vadiole.brick.session.Gain
import vadiole.brick.session.Interruption
import vadiole.brick.session.Presets
import vadiole.brick.session.Session
import vadiole.brick.session.SessionNotification

class DebugState : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val engine = BrickApp.engine
        val store = engine.store
        val state = intent.getStringExtra("state") ?: return
        val minute = 60_000L
        val duration = intent.getLongExtra("duration", 95 * minute)
        val elapsed = intent.getLongExtra("elapsed", 0L)
        val kept = intent.getLongExtra("kept", duration)
        val preset = Presets.find(intent.getStringExtra("preset")) ?: Presets.default
        val now = engine.now()
        val wall = now.wall
        fun lock(): Session? {
            val start = Clock(now.wall - elapsed, now.elapsed - elapsed, now.bootCount, now.network?.minus(elapsed))
            return Session.start(start, duration, preset.id, minDurationMs = 1L, strict = intent.getBooleanExtra("strict", store.strictLocks))
        }
        fun write(session: Session?) {
            if (session == null) {
                Log.w(TAG, "nothing to write for $state")
                return
            }
            store.write(session, notify = true)
            engine.syncService()
        }
        fun resolved(session: Session?) = session?.resolve(now, preset.rules)
        Log.i(TAG, "forcing $state")
        when (state) {
            "idle" -> {
                engine.disarm()
                store.clearSession()
                store.interruptions = emptyList()
                SessionNotification.cancel(context)
            }
            "welcome" -> {
                store.clearSession()
                store.welcomed = false
                store.adminWasActive = false
                store.resetTotals(0L, 0, null)
            }
            "locked" -> write(lock())
            "ready" -> write(resolved(lock())?.reserve())
            "paused" -> write(resolved(resolved(lock())?.reserve())?.begin())
            "ending" -> write(resolved(lock())?.requestEnd())
            "ended" -> store.end(EndReason.Time, wall, plannedEnd = wall, keptMs = kept)
            "ended-late" -> store.end(EndReason.Time, wall - 30 * minute, plannedEnd = wall - 30 * minute, keptMs = kept)
            "ended-early" -> store.end(EndReason.Early, wall, plannedEnd = wall + duration - kept, keptMs = kept)
            "stopped" -> store.end(EndReason.Stopped, wall - 10 * minute, plannedEnd = wall + 40 * minute, keptMs = kept)
            "admin-off" -> store.end(EndReason.Admin, wall - 10 * minute, plannedEnd = wall + 40 * minute, keptMs = kept)
            "gap" -> {
                store.interruptions = listOf(Interruption(wall - 20 * minute, 12 * minute, forceStopped = false))
                store.notifyListeners()
            }
            "offer" -> {
                store.offerDone = false
                store.fullScreenTimerWanted = false
                if (store.lockCount == 0) store.resetTotals(store.totalMs + kept, 1, null)
            }
            "total" -> {
                val total = intent.getLongExtra("total", 3 * 60 * minute)
                val gain = intent.getLongExtra("gain", 0L)
                store.resetTotals(total, maxOf(store.lockCount, 1), if (gain > 0) Gain(total - gain, gain) else null)
            }
            "notice" -> store.finished()?.let { if (it.needsDone) SessionNotification.postEnded(context, it) }
            else -> Log.w(TAG, "unknown state $state")
        }
    }

    private companion object {
        const val TAG = "DebugState"
    }
}
