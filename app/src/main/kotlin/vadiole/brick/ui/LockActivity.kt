package vadiole.brick.ui

import android.app.Activity
import android.app.KeyguardManager
import android.content.Intent
import android.os.Bundle
import android.util.Log
import vadiole.brick.BrickApp
import vadiole.brick.session.LockState
import vadiole.brick.session.SessionStore
import vadiole.brick.ui.common.Copy
import vadiole.brick.ui.common.edgeToEdge
import vadiole.brick.ui.common.finishWith
import vadiole.brick.ui.common.lightBars
import vadiole.brick.ui.lock.LockScreen

class LockActivity : Activity(), LockScreen.Delegate, SessionStore.Listener {
    private val engine get() = BrickApp.engine
    private lateinit var screen: LockScreen
    private var lockOnResume = false
    private var closeAfterDismiss = false
    private var dismissing = false
    private var pauseOnDismiss = false
    private var reserving = false
    private val tick = object : Runnable {
        override fun run() {
            val left = when (val state = render()) {
                is LockState.Paused -> state.pauseLeftMs
                is LockState.Active -> state.leftMs
                else -> 1000L
            }
            window.decorView.postDelayed(this, (left - 1).coerceAtLeast(0L) % 1000L + 1L)
        }
    }
    private val dismiss = Runnable { dismissKeyguard() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        edgeToEdge()
        screen = LockScreen(this, this)
        setContentView(screen)
        lightBars(false)
        lockOnResume = savedInstanceState == null && intent.getBooleanExtra(EXTRA_LOCK, false)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_LOCK, false)) lockOnResume = true
    }

    override fun onResume() {
        super.onResume()
        engine.lockScreenVisible = true
        engine.onEndShown()
        engine.store.addListener(this)
        tick.run()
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
        engine.lockScreenVisible = false
        engine.store.removeListener(this)
        window.decorView.removeCallbacks(tick)
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && dismissing) render()
    }

    override fun onSessionChanged() {
        render()
    }

    override fun onHoldComplete() {
        val reservation = engine.reservation()
        if (reservation == null) {
            render()
            return
        }
        reserving = true
        screen.render(reservation.state, engine.isKeyguardLocked, reservation.session)
        val decor = window.decorView
        decor.postOnAnimation {
            decor.post {
                reserving = false
                engine.reserve(reservation)
                render()
            }
        }
        window.decorView.removeCallbacks(dismiss)
        window.decorView.postDelayed(dismiss, DISMISS_DELAY_MS)
    }

    override fun onUnlock() {
        closeAfterDismiss = engine.state() !is LockState.Active
        dismissKeyguard()
    }

    override fun onLockAgain() {
        engine.lockAgain()
        render()
    }

    override fun onClose() = close()

    private fun close() {
        if ((engine.state() as? LockState.Finished)?.needsDone == true) engine.acknowledge()
        if (!isFinishing) finishWith(android.R.anim.fade_out)
    }

    private fun render(): LockState {
        val state = engine.state()
        if (reserving && state is LockState.Locked) return state
        if (state == LockState.Idle) {
            close()
            return state
        }
        if (dismissing && (pauseOnDismiss && state is LockState.Paused || !engine.isKeyguardLocked && (closeAfterDismiss || state is LockState.Active))) {
            dismissing = false
            if (state is LockState.Reserved) engine.enforce(present = true)
            close()
            return state
        }
        val after = if (state is LockState.Finished) Copy.afterLock(this, engine.interruptions(), state, onStart = false) else null
        screen.render(state, engine.isKeyguardLocked, engine.store.read(), after)
        return state
    }

    private fun dismissKeyguard() {
        if (!engine.isKeyguardLocked) {
            if (closeAfterDismiss) close()
            return
        }
        dismissing = true
        pauseOnDismiss = engine.state() is LockState.Reserved
        getSystemService(KeyguardManager::class.java).requestDismissKeyguard(
            this,
            object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() {
                    Log.i(TAG, "keyguard dismissed")
                    engine.enforce(present = true)
                    dismissing = false
                    if (closeAfterDismiss || engine.state() is LockState.Paused) close() else render()
                }

                override fun onDismissCancelled() {
                    dismissing = false
                    if (closeAfterDismiss) close() else render()
                }

                override fun onDismissError() {
                    dismissing = false
                    render()
                }
            },
        )
    }

    companion object {
        const val EXTRA_LOCK = "lock"
        const val EXTRA_END = "end"
        private const val DISMISS_DELAY_MS = 400L
        private const val LOCK_DELAY_MS = 300L
        private const val TAG = "LockActivity"
    }
}
