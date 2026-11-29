package vadiole.brick.ui

import android.annotation.SuppressLint
import android.app.Activity
import android.app.ActivityOptions
import android.app.KeyguardManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.util.Log
import android.widget.FrameLayout
import android.window.SplashScreen
import vadiole.brick.BrickApp
import vadiole.brick.session.EndEarly
import vadiole.brick.session.LockState
import vadiole.brick.session.Pause
import vadiole.brick.session.SessionNotification
import vadiole.brick.session.SessionStore
import vadiole.brick.ui.common.finishWith
import vadiole.brick.ui.kit.Back
import vadiole.brick.ui.kit.Colors
import vadiole.brick.ui.kit.Nav
import vadiole.brick.ui.kit.Route
import vadiole.brick.ui.kit.edgeToEdge
import vadiole.brick.ui.lock.EndEarlySheet
import vadiole.brick.ui.lock.LockScreen
import vadiole.brick.ui.lock.PauseSheet

class LockActivity : Activity(), LockScreen.Delegate, SessionStore.Listener {
    private enum class LockRoute : Route { Lock, Pause, End }

    private enum class After { Pause, Done, Close }

    private val engine get() = BrickApp.engine
    private lateinit var colors: Colors
    private lateinit var nav: Nav
    private lateinit var back: Back
    private var screen: LockScreen? = null
    private var lockOnResume = false
    private var dismissing = false
    private var reserving = false
    private var leaving = false
    private var resumed = false
    private var shownActive = false
    private var restoredLabel: String? = null
    private var restoredEnded = false
    private var restoredAngle = 0f
    private val tick = object : Runnable {
        override fun run() {
            val left = when (val state = render()) {
                is LockState.Paused -> if (state.endsLock) state.leftMs else state.pauseLeftMs
                is LockState.EndingEarly -> state.waitLeftMs
                is LockState.Active -> state.leftMs
                else -> return
            }
            window.decorView.postDelayed(this, (left - 1).coerceAtLeast(0L) % 1000L + 1L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null && !engine.route().showsLock) {
            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            finish()
            return
        }
        colors = Colors.lock(this)
        edgeToEdge(colors)
        if (savedInstanceState != null) {
            restoredEnded = savedInstanceState.getBoolean(STATE_ENDED)
            restoredLabel = savedInstanceState.getString(STATE_LABEL)
            restoredAngle = savedInstanceState.getFloat(STATE_ANGLE)
        }
        val container = object : FrameLayout(this) {
            override fun dispatchSaveInstanceState(container: android.util.SparseArray<android.os.Parcelable>) = Unit

            override fun dispatchRestoreInstanceState(container: android.util.SparseArray<android.os.Parcelable>) = Unit
        }
        nav = Nav(container, LockRoute.entries) { route ->
            when (route as LockRoute) {
                LockRoute.Lock -> LockScreen(this, colors, this).also { screen = it }
                LockRoute.Pause -> pauseSheet()
                LockRoute.End -> endSheet()
            }
        }
        back = Back(this, nav)
        nav.onChange = { back.update() }
        val restored = savedInstanceState?.getBundle(STATE_NAV)?.let(nav::restore) ?: false
        if (!restored) nav.setRoot(LockRoute.Lock)
        setContentView(container)
        lockOnResume = savedInstanceState == null && intent.getBooleanExtra(EXTRA_LOCK, false)
        if (savedInstanceState == null) openFromIntent(intent)
    }

    private fun openFromIntent(intent: Intent) {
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
        return PauseSheet(this, colors, pause, locked?.endAt ?: 0L, locked != null && pause.pauseMs >= locked.leftMs) { onHoldComplete() }
    }

    private fun endSheet(): EndEarlySheet {
        val state = engine.state()
        val endEarly = when (state) {
            is LockState.Locked -> state.endEarly
            is LockState.Paused -> state.endEarly
            else -> null
        } as? EndEarly.Available
        val endAt = (state as? LockState.Active)?.endAt ?: 0L
        return EndEarlySheet(this, colors, endEarly?.waitMs ?: 0L, endEarly?.endsAt ?: 0L, endAt) { onEndConfirmed() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_LOCK, false)) lockOnResume = true
        openFromIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        resumed = true
        engine.lockScreenVisible = true
        engine.onEndShown()
        engine.store.addListener(this)
        tick.run()
        updateVisible()
        if (lockOnResume) {
            lockOnResume = false
            window.decorView.viewTreeObserver.registerFrameCommitCallback {
                window.decorView.postDelayed({
                    engine.lockNow()
                    engine.syncService()
                }, LOCK_DELAY_MS)
            }
        } else {
            engine.syncService()
        }
    }

    override fun onPause() {
        resumed = false
        shownActive = false
        updateVisible()
        engine.lockScreenVisible = false
        engine.store.removeListener(this)
        window.decorView.removeCallbacks(tick)
        super.onPause()
    }

    override fun onStop() {
        super.onStop()
        if (isChangingConfigurations || isFinishing || leaving) return
        val finished = engine.state() as? LockState.Finished ?: return
        if (finished.needsDone && !engine.isKeyguardLocked && getSystemService(PowerManager::class.java).isInteractive) {
            leaving = true
            engine.acknowledge()
            finish()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        updateVisible()
        if (hasFocus) render()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (!::nav.isInitialized) return
        outState.putBundle(STATE_NAV, nav.save())
        val screen = screen ?: return
        outState.putBoolean(STATE_ENDED, screen.ended && screen.entered)
        outState.putString(STATE_LABEL, screen.endLabel)
        outState.putFloat(STATE_ANGLE, screen.angle)
    }

    @SuppressLint("GestureBackNavigation")
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        @Suppress("DEPRECATION")
        if (!nav.pop()) super.onBackPressed()
    }

    private fun updateVisible() {
        screen?.setVisibleNow(resumed && getSystemService(PowerManager::class.java).isInteractive)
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
        val decor = window.decorView
        decor.postOnAnimation {
            decor.post {
                reserving = false
                engine.reserve(reservation)
                if (engine.state() is LockState.Paused && !engine.isKeyguardLocked) close() else unlock(After.Pause)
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
        if (leaving) return
        leaving = true
        engine.acknowledge()
        val options = ActivityOptions.makeCustomAnimation(this, android.R.anim.fade_in, android.R.anim.fade_out)
        if (Build.VERSION.SDK_INT >= 33) options.setSplashScreenStyle(SplashScreen.SPLASH_SCREEN_STYLE_SOLID_COLOR)
        startActivity(Intent(this, MainActivity::class.java).putExtra(MainActivity.EXTRA_FROM_LOCK, true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), options.toBundle())
        finishWith(android.R.anim.fade_out)
    }

    private fun close() {
        if (!isFinishing) finishWith(android.R.anim.fade_out)
    }

    private fun render(): LockState {
        val state = engine.state()
        if (leaving || isFinishing) return state
        if (reserving && state is LockState.Locked) return state
        val screen = screen ?: return state
        when (state) {
            LockState.Idle -> close()
            is LockState.Finished -> if (state.needsDone) showEnd(screen, state) else close()
            is LockState.Active -> {
                if (dismissing && state is LockState.Paused && !engine.isKeyguardLocked) {
                    dismissing = false
                    close()
                    return state
                }
                if (resumed) shownActive = true
                screen.render(state, engine.isKeyguardLocked)
                syncSheets(state)
            }
        }
        return state
    }

    private fun syncSheets(state: LockState.Active) {
        val top = nav.current()
        val keep = when (top) {
            is PauseSheet -> state is LockState.Locked && state.pause is Pause.Available
            is EndEarlySheet -> (state as? LockState.Locked)?.endEarly is EndEarly.Available || (state as? LockState.Paused)?.endEarly is EndEarly.Available
            else -> true
        }
        if (!keep) nav.pop()
    }

    private fun showEnd(screen: LockScreen, state: LockState.Finished) {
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
        getSystemService(KeyguardManager::class.java).requestDismissKeyguard(
            this,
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
            After.Close -> close()
            After.Pause -> {
                engine.enforce(present = true)
                if (engine.state() is LockState.Paused) close() else render()
            }
        }
    }

    companion object {
        const val EXTRA_LOCK = "lock"
        const val EXTRA_END = "end"
        private const val LOCK_DELAY_MS = 300L
        private const val STATE_NAV = "nav"
        private const val STATE_ENDED = "ended"
        private const val STATE_LABEL = "label"
        private const val STATE_ANGLE = "angle"
        private const val TAG = "LockActivity"
    }
}
