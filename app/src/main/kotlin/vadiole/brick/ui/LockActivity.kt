package vadiole.brick.ui

import android.app.Activity
import android.app.KeyguardManager
import android.content.Intent
import android.os.Bundle
import android.util.Log
import vadiole.brick.BrickApp
import vadiole.brick.session.SessionStore
import vadiole.brick.ui.lock.LockScreen

class LockActivity : Activity(), LockScreen.Delegate, SessionStore.Listener {
    private val engine get() = BrickApp.engine
    private lateinit var screen: LockScreen
    private var lockOnResume = false
    private val tick = object : Runnable {
        override fun run() {
            render()
            val view = window.decorView
            view.postDelayed(this, 1000L - System.currentTimeMillis() % 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        screen = LockScreen(this, this)
        setContentView(screen.scrolling())
        lockOnResume = savedInstanceState == null && intent.getBooleanExtra(EXTRA_LOCK, false)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_LOCK, false)) lockOnResume = true
    }

    override fun onResume() {
        super.onResume()
        engine.store.addListener(this)
        tick.run()
        if (lockOnResume) {
            lockOnResume = false
            window.decorView.post {
                engine.lockNow()
                engine.syncService()
            }
        } else {
            engine.syncService()
        }
    }

    override fun onPause() {
        engine.store.removeListener(this)
        window.decorView.removeCallbacks(tick)
        super.onPause()
    }

    override fun onSessionChanged() = render()

    override fun onHoldComplete() {
        if (!engine.reserve()) return
        render()
        window.decorView.postDelayed(::dismissKeyguard, DISMISS_DELAY_MS)
    }

    override fun onUnlock() = dismissKeyguard()

    override fun onLockAgain() {
        engine.lockAgain()
        render()
    }

    override fun onClose() = finish()

    private fun render() {
        screen.render(engine.state(), engine.isKeyguardLocked)
    }

    private fun dismissKeyguard() {
        if (!engine.isKeyguardLocked) return
        getSystemService(KeyguardManager::class.java).requestDismissKeyguard(
            this,
            object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() {
                    Log.i(TAG, "keyguard dismissed for a pause")
                    render()
                }

                override fun onDismissCancelled() = render()

                override fun onDismissError() = render()
            },
        )
    }

    companion object {
        const val EXTRA_LOCK = "lock"
        private const val DISMISS_DELAY_MS = 400L
        private const val TAG = "LockActivity"
    }
}
