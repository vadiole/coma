package vadiole.brick.ui

import android.Manifest
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import vadiole.brick.BrickApp
import vadiole.brick.DebugGestures
import vadiole.brick.R
import vadiole.brick.session.LockState
import vadiole.brick.session.Preset
import vadiole.brick.session.Presets
import vadiole.brick.session.SessionNotification
import vadiole.brick.ui.common.Palette
import vadiole.brick.ui.common.Screen
import vadiole.brick.ui.common.animatorsEnabled
import vadiole.brick.ui.common.blend
import vadiole.brick.ui.common.edgeToEdge
import vadiole.brick.ui.common.lightBars
import vadiole.brick.ui.setup.SetupScreen
import vadiole.brick.ui.setup.SetupStep
import vadiole.brick.ui.start.StartScreen
import vadiole.brick.ui.undo.UndoScreen

class MainActivity : Activity() {
    private val engine get() = BrickApp.engine
    private val store get() = engine.store
    private lateinit var host: FrameLayout
    private var current: Screen? = null
    private var backdrop: ValueAnimator? = null
    private var backgroundColor = 0
    private var adminDeclined = false
    private var notificationsDeclined = false
    private val systemPalette get() = Palette(resources.configuration.isNightModeActive)
    private var backCallback: OnBackInvokedCallback? = null
    private var restoredMinutes = 0
    private var restoredPreset: Preset? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            restoredMinutes = savedInstanceState.getInt(STATE_MINUTES)
            restoredPreset = Presets.find(savedInstanceState.getString(STATE_PRESET))
            adminDeclined = savedInstanceState.getBoolean(STATE_ADMIN_DECLINED)
            notificationsDeclined = savedInstanceState.getBoolean(STATE_NOTIFICATIONS_DECLINED)
        }
        edgeToEdge()
        host = FrameLayout(this)
        backgroundColor = systemPalette.background
        host.setBackgroundColor(backgroundColor)
        window.setBackgroundDrawable(null)
        setContentView(host)
        lightBars(!systemPalette.night)
        if (Build.VERSION.SDK_INT >= 33) {
            val callback = OnBackInvokedCallback { if (current?.onBack() != true) finish() }
            backCallback = callback
            onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, callback)
        }
    }

    @SuppressLint("GestureBackNavigation")
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (current?.onBack() == true) return
        @Suppress("DEPRECATION")
        super.onBackPressed()
    }

    override fun onResume() {
        super.onResume()
        DebugGestures.attach(this) { name -> SetupStep.entries.firstOrNull { it.name == name }?.let(::showSetup) ?: showStart(animate = true) }
        engine.syncService()
        if (engine.isAdminActive) store.adminWasActive = true
        route()
    }

    override fun onPause() {
        DebugGestures.detach(this)
        super.onPause()
    }

    override fun onStop() {
        super.onStop()
        if (current is UndoScreen) showStart(animate = false)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        (current as? StartScreen)?.let {
            outState.putInt(STATE_MINUTES, it.minutes)
            outState.putString(STATE_PRESET, it.selected.id)
        }
        outState.putBoolean(STATE_ADMIN_DECLINED, adminDeclined)
        outState.putBoolean(STATE_NOTIFICATIONS_DECLINED, notificationsDeclined)
    }

    override fun onDestroy() {
        if (Build.VERSION.SDK_INT >= 33) backCallback?.let { onBackInvokedDispatcher.unregisterOnBackInvokedCallback(it) }
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_ADMIN) adminDeclined = resultCode != RESULT_OK && !engine.isAdminActive
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_NOTIFICATIONS) {
            notificationsDeclined = grantResults.firstOrNull() != PackageManager.PERMISSION_GRANTED
            route()
        }
    }

    private fun route() {
        if (engine.state() is LockState.Active) {
            startActivity(Intent(this, LockActivity::class.java))
            finish()
            return
        }
        if (current is UndoScreen) return
        val step = setupStep()
        if (step != null) showSetup(step) else showStart(animate = current != null)
    }

    private fun setupStep(): SetupStep? = when {
        !engine.isLockScreenSecure -> SetupStep.LockScreen
        !engine.isAdminActive -> when {
            adminDeclined -> SetupStep.AdminDeclined
            store.adminWasActive -> SetupStep.AdminOff
            else -> SetupStep.Admin
        }
        !engine.notificationsEnabled -> when {
            !notificationsDeclined && !store.notificationsAsked -> SetupStep.Notifications
            canAskNotifications() -> SetupStep.NotificationsRetry
            else -> SetupStep.NotificationsDeclined
        }
        engine.notificationsHidden -> SetupStep.NotificationsHidden
        engine.isBackgroundRestricted -> SetupStep.Background
        else -> null
    }

    private fun canAskNotifications(): Boolean =
        Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)

    private fun showSetup(step: SetupStep) {
        val screen = current as? SetupScreen ?: SetupScreen(this, systemPalette, ::onSetupAction).also { show(it, animate = current != null) }
        screen.show(step)
    }

    private fun onSetupAction(step: SetupStep) {
        when (step) {
            SetupStep.LockScreen -> open(Intent(Settings.ACTION_SECURITY_SETTINGS))
            SetupStep.Admin, SetupStep.AdminDeclined, SetupStep.AdminOff -> requestAdmin()
            SetupStep.Notifications -> askNotifications()
            SetupStep.NotificationsRetry -> askNotifications()
            SetupStep.NotificationsDeclined -> openNotificationSettings()
            SetupStep.NotificationsHidden -> openLockScreenNotificationSettings()
            SetupStep.Background -> open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
        }
    }

    private fun showStart(animate: Boolean) {
        if (current is StartScreen) return
        val minutes = restoredMinutes.takeIf { it > 0 } ?: (store.lastDurationMs / 60_000L).toInt()
        val preset = restoredPreset ?: store.lastPreset
        restoredMinutes = 0
        restoredPreset = null
        show(StartScreen(this, systemPalette, minutes, preset, ::onLock), animate)
    }

    private fun onLock(minutes: Int, preset: Preset) {
        store.lastDurationMs = minutes * 60_000L
        store.lastPreset = preset
        if (setupStep() != null || !engine.canStart) {
            route()
            return
        }
        show(UndoScreen(this, minutes, preset, onCancel = {
            showStart(animate = true)
            (current as? StartScreen)?.fromUndo = true
        }, onElapsed = ::startLock), animate = true)
    }

    private fun startLock() {
        if (!engine.start(store.lastDurationMs, store.lastPreset)) {
            showStart(animate = true)
            return
        }
        startActivity(Intent(this, LockActivity::class.java).putExtra(LockActivity.EXTRA_LOCK, true))
        if (Build.VERSION.SDK_INT >= 34) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
        finish()
    }

    private fun show(screen: Screen, animate: Boolean) {
        val old = current
        current = screen
        val target = screen.palette.background
        val light = !screen.palette.night
        host.addView(screen, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        screen.requestApplyInsets()
        backdrop?.cancel()
        if (old == null || !animate || !animatorsEnabled) {
            old?.let(host::removeView)
            setBackdrop(target)
            lightBars(light)
            screen.post { screen.onShown() }
            return
        }
        old.isEnabled = false
        old.animate().cancel()
        old.animate().alpha(0f).setDuration(EXIT_MS).setInterpolator(EXIT).withEndAction { host.removeView(old) }.start()
        screen.alpha = 0f
        screen.animate().alpha(1f).setDuration(SCREEN_MS).setInterpolator(ENTER).withEndAction { screen.onShown() }.start()
        val from = backgroundColor
        if (from != target) {
            var flipped = false
            backdrop = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = SCREEN_MS
                interpolator = ENTER
                addUpdateListener {
                    setBackdrop(blend(from, target, it.animatedValue as Float))
                    if (!flipped && it.currentPlayTime >= SCREEN_MS / 2) {
                        flipped = true
                        lightBars(light)
                    }
                }
                start()
            }
        } else {
            lightBars(light)
        }
    }

    private fun setBackdrop(color: Int) {
        backgroundColor = color
        host.setBackgroundColor(color)
    }

    private fun requestAdmin() {
        adminDeclined = false
        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
            .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, engine.admin)
            .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, getString(R.string.setup_admin_explanation, getString(R.string.app_name)))
        try {
            @Suppress("DEPRECATION")
            startActivityForResult(intent, REQUEST_ADMIN)
        } catch (_: ActivityNotFoundException) {
        }
    }

    private fun askNotifications() {
        store.notificationsAsked = true
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_NOTIFICATIONS)
        } else {
            openNotificationSettings()
        }
    }

    private fun openNotificationSettings() {
        open(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
    }

    private fun openLockScreenNotificationSettings() {
        if (engine.channelHidden) {
            open(
                Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                    .putExtra(Settings.EXTRA_CHANNEL_ID, SessionNotification.CHANNEL_ID),
            )
        } else if (!open(Intent(ACTION_NOTIFICATION_SETTINGS))) {
            openNotificationSettings()
        }
    }

    private fun open(intent: Intent): Boolean = try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }

    private companion object {
        const val REQUEST_ADMIN = 1
        const val REQUEST_NOTIFICATIONS = 2
        const val STATE_MINUTES = "minutes"
        const val STATE_PRESET = "preset"
        const val STATE_ADMIN_DECLINED = "admin_declined"
        const val STATE_NOTIFICATIONS_DECLINED = "notifications_declined"
        const val SCREEN_MS = 260L
        const val EXIT_MS = 140L
        const val ACTION_NOTIFICATION_SETTINGS = "android.settings.NOTIFICATION_SETTINGS"
        val ENTER = PathInterpolator(0.32f, 0.72f, 0f, 1f)
        val EXIT = PathInterpolator(0.4f, 0f, 1f, 1f)
    }
}
