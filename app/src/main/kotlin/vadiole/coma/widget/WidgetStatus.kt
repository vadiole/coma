package vadiole.coma.widget

import vadiole.coma.ComaApp
import vadiole.coma.session.EndKind
import vadiole.coma.session.EndReason
import vadiole.coma.session.LockState

sealed interface WidgetStatus {
    val opensLock: Boolean get() = this !is Early

    data class Locked(val endAt: Long) : WidgetStatus

    data class Paused(val until: Long, val endsLock: Boolean) : WidgetStatus

    data class Ending(val until: Long) : WidgetStatus

    data class Early(val endedAt: Long, val reason: EndReason) : WidgetStatus

    companion object {
        fun of(): WidgetStatus? {
            val engine = ComaApp.engine
            return when (val state = engine.state()) {
                is LockState.Locked -> Locked(state.endAt)
                is LockState.Reserved -> Locked(state.endAt)
                is LockState.Paused -> Paused(if (state.endsLock) state.endAt else state.pauseEndAt, state.endsLock)
                is LockState.EndingEarly -> Ending(state.endsEarlyAt)
                is LockState.Finished -> state.takeIf { it.kind == EndKind.Interrupted && engine.store.finishedSeen != it.endedAt }?.let { Early(it.endedAt, it.reason) }
                LockState.Idle -> null
            }
        }
    }
}
