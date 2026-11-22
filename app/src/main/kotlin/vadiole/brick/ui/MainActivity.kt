package vadiole.brick.ui

import android.Manifest
import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import vadiole.brick.BrickApp
import vadiole.brick.DebugGestures
import vadiole.brick.R
import vadiole.brick.session.Preset
import vadiole.brick.session.LockState
import vadiole.brick.ui.common.Page
import vadiole.brick.ui.setup.SetupScreen
import vadiole.brick.ui.start.StartScreen
import vadiole.brick.ui.undo.UndoScreen

class MainActivity : Activity(), StartScreen.Delegate {
    private val engine get() = BrickApp.engine
    private val store get() = engine.store
    private var current: Page? = null

    private val notificationsOn: Boolean get() = engine.notificationsEnabled

    override fun onResume() {
        super.onResume()
        DebugGestures.attach(this)
        engine.syncService()
        when {
            engine.state() is LockState.Active -> openSession(lock = false)
            !engine.isAdminActive -> show(SetupScreen(this, needsAdmin = true, ::requestAdmin))
            !notificationsOn && !store.notificationsAsked -> show(SetupScreen(this, needsAdmin = false, ::askNotifications))
            else -> showStart()
        }
    }

    override fun onPause() {
        DebugGestures.detach(this)
        super.onPause()
    }

    override fun onStop() {
        super.onStop()
        if (current is UndoScreen) showStart()
    }

    override fun onStartRequested(durationMs: Long, preset: Preset) {
        store.lastDurationMs = durationMs
        store.lastPreset = preset
        if (!engine.canStart || !notificationsOn) {
            showStart()
            return
        }
        show(UndoScreen(this, onCancel = ::showStart, onElapsed = ::startSession))
    }

    override fun onFixNotifications() {
        val denied = Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (denied && (!store.notificationsAsked || shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))) {
            askNotifications()
        } else {
            openNotificationSettings()
        }
    }

    private fun openNotificationSettings() {
        open(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
    }

    override fun onFixLockScreen() {
        open(Intent(Settings.ACTION_SECURITY_SETTINGS))
    }

    private fun startSession() {
        if (!engine.start(store.lastDurationMs, store.lastPreset)) {
            showStart()
            return
        }
        openSession(lock = true)
    }

    private fun openSession(lock: Boolean) {
        startActivity(Intent(this, LockActivity::class.java).putExtra(LockActivity.EXTRA_LOCK, lock))
        finish()
    }

    private fun showStart() {
        val screen = current as? StartScreen ?: StartScreen(this, store.lastDurationMs, store.lastPreset, this).also(::show)
        screen.bind(
            when {
                !engine.isLockScreenSecure -> StartScreen.Blocker.LockScreen
                !notificationsOn -> StartScreen.Blocker.Notifications
                else -> StartScreen.Blocker.None
            },
        )
    }

    private fun show(screen: Page) {
        current = screen
        setContentView(screen.scrolling())
    }

    private fun requestAdmin() {
        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
            .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, engine.admin)
            .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, getString(R.string.setup_admin_explanation))
        open(intent)
    }

    private fun askNotifications() {
        store.notificationsAsked = true
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        } else {
            openNotificationSettings()
        }
    }

    private fun open(intent: Intent) {
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
        }
    }
}
