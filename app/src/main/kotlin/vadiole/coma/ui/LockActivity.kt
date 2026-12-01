package vadiole.coma.ui

import android.annotation.SuppressLint
import android.app.Activity
import android.app.ActivityOptions
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.window.SplashScreen
import vadiole.coma.ComaApp
import vadiole.coma.ui.common.finishWith
import vadiole.coma.ui.kit.edgeToEdge
import vadiole.coma.ui.lock.LockHost

class LockActivity : Activity() {
    private lateinit var host: LockHost

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null && !ComaApp.engine.route().showsLock) {
            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            finish()
            return
        }
        if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(false)
        host = LockHost(this, savedInstanceState?.getBundle(STATE_LOCK), overKeyguard = true, onExit = ::close, onFinished = ::done)
        edgeToEdge(host.colors)
        setContentView(host.view)
        if (savedInstanceState == null) host.open(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        host.open(intent)
    }

    override fun onResume() {
        super.onResume()
        host.resume()
    }

    override fun onPause() {
        host.pause()
        super.onPause()
    }

    override fun onStop() {
        super.onStop()
        host.stop(isChangingConfigurations)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        host.focus(hasFocus)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (::host.isInitialized) outState.putBundle(STATE_LOCK, host.save())
    }

    @SuppressLint("GestureBackNavigation")
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        @Suppress("DEPRECATION")
        if (!host.pop()) super.onBackPressed()
    }

    private fun done() {
        val options = ActivityOptions.makeCustomAnimation(this, android.R.anim.fade_in, android.R.anim.fade_out)
        if (Build.VERSION.SDK_INT >= 33) options.setSplashScreenStyle(SplashScreen.SPLASH_SCREEN_STYLE_SOLID_COLOR)
        startActivity(Intent(this, MainActivity::class.java).putExtra(MainActivity.EXTRA_FROM_LOCK, true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), options.toBundle())
        finishWith(android.R.anim.fade_out)
    }

    private fun close() {
        if (!isFinishing) finishWith(android.R.anim.fade_out)
    }

    private companion object {
        const val STATE_LOCK = "lock"
    }
}
