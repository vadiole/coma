package vadiole.coma.ui

import android.app.Activity
import android.app.KeyguardManager
import android.content.Intent
import android.os.Bundle
import android.os.Parcelable
import android.util.Log
import android.util.SparseArray
import android.widget.FrameLayout
import vadiole.coma.ComaApp
import vadiole.coma.session.EndEarly
import vadiole.coma.session.LockState
import vadiole.coma.session.Pause
import vadiole.coma.session.SessionNotification
import vadiole.coma.session.SessionStore
import vadiole.coma.ui.common.Back
import vadiole.coma.ui.common.Colors
import vadiole.coma.ui.common.Nav
import vadiole.coma.ui.common.Route

class LockHost(
    private val activity: Activity,
    saved: Bundle?,
    private val overKeyguard: Boolean,
    private val onExit: () -> Unit,
    private val onFinished: () -> Unit,
) : LockScreen.Delegate, SessionStore.Listener {
    private enum class LockRoute : Route { Lock, Pause, End }

    private enum class After { Pause, Done, Close }

    private val engine get() = ComaApp.engine
    val colors: Colors = Colors.lock(activity)
    val view: FrameLayout = object : FrameLayout(activity) {
        override fun dispatchSaveInstanceState(container: SparseArray<Parcelable>) = Unit

        override fun dispatchRestoreInstanceState(container: SparseArray<Parcelable>) = Unit
    }
    private val nav: Nav
    private val back: Back
    private var screen: LockScreen? = null
    private var dismissing = false
    private var reserving = false
    private var resumed = false
    private var shownActive = false
    private val restoredEnded = saved?.getBoolean(STATE_ENDED) ?: false
    private val restoredLabel = saved?.getString(STATE_LABEL)
    private val restoredAngle = saved?.getFloat(STATE_ANGLE) ?: 0f
    var gone = false
        private set
    val ended: Boolean get() = screen?.ended == true
    private val tick = object : Runnable {
        override fun run() {
            val state = render() as? LockState.Active ?: return
            val left = screen?.countdownMs ?: state.leftMs
            view.postDelayed(this, (left - 1).coerceAtLeast(0L) % 1000L + 1L)
        }
    }

    init {
        nav = Nav(view, LockRoute.entries) { route ->
            when (route as LockRoute) {
                LockRoute.Lock -> LockScreen(activity, colors, this).also { screen = it }
                LockRoute.Pause -> pauseSheet()
                LockRoute.End -> endSheet()
            }
        }
        back = Back(activity, nav) { !gone }
        nav.onChange = { back.update() }
        val restored = saved?.getBundle(STATE_NAV)?.let(nav::restore) ?: false
        if (!restored) nav.setRoot(LockRoute.Lock)
    }

    fun open(intent: Intent) {
        if (!intent.getBooleanExtra(SessionNotification.EXTRA_PAUSE, false)) return
        intent.removeExtra(SessionNotification.EXTRA_PAUSE)
        if (nav.current() !is PauseSheet) {
            while (nav.canPop()) nav.pop()
            onEmergencyPause()
        }
    }

    private fun pauseSheet(): PauseSheet {
        val locked = engine.state() as? LockState.Locked
        val pause = locked?.pause as? Pause.Available ?: Pause.Available(0L, null, null)
        return PauseSheet(activity, colors, pause, locked?.endAt ?: 0L, locked != null && pause.pauseMs >= locked.leftMs) { onHoldComplete() }
    }

    private fun endSheet(): EndEarlySheet {
        val state = engine.state()
        val endEarly = endEarly(state)
        val endAt = (state as? LockState.Active)?.endAt ?: 0L
        return EndEarlySheet(activity, colors, endEarly?.waitMs ?: 0L, endEarly?.endsAt ?: 0L, endAt) { onEndConfirmed() }
    }

    fun resume(sync: Boolean = true) {
        if (gone || resumed) return
        resumed = true
        engine.lockScreenVisible = true
        engine.onEndShown()
        engine.store.addListener(this)
        tick.run()
        updateVisible()
        if (sync) engine.syncService()
    }

    fun pause() {
        if (!resumed) return
        resumed = false
        shownActive = false
        updateVisible()
        engine.lockScreenVisible = false
        engine.store.removeListener(this)
        view.removeCallbacks(tick)
    }

    fun lockSoon(handOff: Boolean) {
        activity.window.decorView.viewTreeObserver.registerFrameCommitCallback {
            view.postDelayed({
                if (handOff) engine.showLock(onScreen = true)
                engine.lockNow()
                engine.syncService()
            }, LOCK_DELAY_MS)
        }
    }

    fun stop(changing: Boolean) {
        if (changing || gone || activity.isFinishing) return
        val finished = engine.state() as? LockState.Finished ?: return
        if (finished.needsDone && !engine.keyguardUp) {
            gone = true
            engine.acknowledge()
            onExit()
        }
    }

    fun focus(hasFocus: Boolean) {
        updateVisible()
        if (hasFocus) render()
    }

    fun save(): Bundle {
        val out = Bundle()
        out.putBundle(STATE_NAV, nav.save())
        val screen = screen ?: return out
        out.putBoolean(STATE_ENDED, screen.ended && screen.entered)
        out.putString(STATE_LABEL, screen.endLabel)
        out.putFloat(STATE_ANGLE, screen.angle)
        return out
    }

    fun pop(): Boolean = nav.pop()

    fun release() {
        pause()
        gone = true
        back.clear()
    }

    private fun updateVisible() {
        screen?.setVisibleNow(resumed && engine.isInteractive)
    }

    override fun onSessionChanged() {
        render()
    }

    override fun onEmergencyPause() {
        if (engine.state().let { it is LockState.Locked && it.pause is Pause.Available }) nav.push(LockRoute.Pause)
    }

    override fun onEndEarly() {
        nav.push(LockRoute.End)
    }

    private fun onHoldComplete() {
        val reservation = engine.reservation()
        nav.pop()
        if (reservation == null) {
            render()
            return
        }
        reserving = true
        screen?.render(reservation.state, engine.isKeyguardLocked)
        view.postOnAnimation {
            view.post {
                reserving = false
                engine.reserve(reservation)
                if (engine.state() is LockState.Paused && !engine.isKeyguardLocked) unlocked() else unlock(After.Pause)
            }
        }
    }

    private fun onEndConfirmed() {
        nav.pop()
        engine.requestEnd()
        render()
    }

    override fun onUnlock() {
        unlock(if (engine.state() is LockState.Paused) After.Close else After.Pause)
    }

    override fun onLockNow() {
        engine.lockAgain()
        render()
    }

    override fun onKeepLocked() {
        engine.lockAgain()
        render()
    }

    override fun onDone() {
        unlock(After.Done)
    }

    private fun done() {
        if (gone) return
        gone = true
        engine.acknowledge()
        onFinished()
    }

    private fun leave() {
        if (gone) return
        gone = true
        onExit()
    }

    private fun unlocked() {
        if (overKeyguard) leave() else render()
    }

    private fun render(): LockState {
        val state = engine.state()
        if (gone || activity.isFinishing) return state
        if (reserving && state is LockState.Locked) return state
        if (state is LockState.Active && this.screen?.ended == true) nav.setRoot(LockRoute.Lock)
        val screen = screen ?: return state
        when (state) {
            LockState.Idle -> leave()
            is LockState.Finished -> if (state.needsDone) showEnd(screen, state) else leave()
            is LockState.Active -> {
                if (dismissing && state is LockState.Paused && !engine.isKeyguardLocked) {
                    dismissing = false
                    unlocked()
                    return state
                }
                if (resumed) shownActive = true
                screen.render(state, engine.isKeyguardLocked)
                syncSheets(state)
            }
        }
        return state
    }

    private fun endEarly(state: LockState): EndEarly.Available? = when (state) {
        is LockState.Locked -> state.endEarly
        is LockState.Paused -> state.endEarly
        else -> null
    } as? EndEarly.Available

    private fun syncSheets(state: LockState.Active) {
        val top = nav.current()
        val keep = when (top) {
            is PauseSheet -> state is LockState.Locked && state.pause is Pause.Available
            is EndEarlySheet -> endEarly(state)?.also { top.update(it.endsAt) } != null
            else -> true
        }
        if (!keep) nav.pop()
    }

    private fun showEnd(screen: LockScreen, state: LockState.Finished) {
        screen.endLocked = engine.isKeyguardLocked
        if (screen.ended) return
        while (nav.canPop()) nav.pop()
        val atZero = shownActive && resumed
        screen.end(state, atZero, if (restoredEnded) restoredLabel else null, played = restoredEnded)
        if (restoredEnded) screen.angle = restoredAngle
        updateVisible()
    }

    private fun unlock(after: After) {
        if (!engine.isKeyguardLocked) {
            finishUnlock(after)
            return
        }
        dismissing = true
        activity.getSystemService(KeyguardManager::class.java).requestDismissKeyguard(
            activity,
            object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() {
                    Log.i(TAG, "keyguard dismissed")
                    dismissing = false
                    finishUnlock(after)
                }

                override fun onDismissCancelled() {
                    dismissing = false
                    render()
                }

                override fun onDismissError() {
                    dismissing = false
                    render()
                }
            },
        )
    }

    private fun finishUnlock(after: After) {
        when (after) {
            After.Done -> done()
            After.Close -> unlocked()
            After.Pause -> {
                engine.enforce(present = true)
                if (engine.state() is LockState.Paused) unlocked() else render()
            }
        }
    }

    private companion object {
        const val LOCK_DELAY_MS = 300L
        const val STATE_NAV = "nav"
        const val STATE_ENDED = "ended"
        const val STATE_LABEL = "label"
        const val STATE_ANGLE = "angle"
        const val TAG = "LockHost"
    }
}
