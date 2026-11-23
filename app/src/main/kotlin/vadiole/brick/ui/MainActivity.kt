package vadiole.brick.ui

import android.Manifest
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Activity
import android.app.AppOpsManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.animation.LinearInterpolator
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
import vadiole.brick.session.Requirement
import vadiole.brick.ui.common.Copy
import vadiole.brick.ui.common.Palette
import vadiole.brick.ui.common.Screen
import vadiole.brick.ui.common.animatorsEnabled
import vadiole.brick.ui.common.blend
import vadiole.brick.ui.common.edgeToEdge
import vadiole.brick.ui.common.finishWith
import vadiole.brick.ui.common.lightBars
import vadiole.brick.ui.common.startCut
import vadiole.brick.ui.setup.SetupScreen
import vadiole.brick.ui.setup.SetupStep
import vadiole.brick.ui.start.StartScreen
import vadiole.brick.ui.undo.UndoScreen
import vadiole.brick.widget.BrickWidget

class MainActivity : Activity() {
    private val engine get() = BrickApp.engine
    private val store get() = engine.store
    private val readiness get() = engine.readiness
    private lateinit var host: FrameLayout
    private var current: Screen? = null
    private var backdrop: ValueAnimator? = null
    private var backgroundColor = 0
    private var adminDeclined = false
    private var notificationsDeclined = false
    private val systemPalette get() = Palette(resources.configuration.isNightModeActive)
    private var backCallback: OnBackInvokedCallback? = null
    private var restoredMinutes = 0
    private var overlayWatch: AppOpsManager.OnOpChangedListener? = null
    private var restoredPreset: Preset? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            restoredMinutes = savedInstanceState.getInt(STATE_MINUTES)
            restoredPreset = Presets.find(savedInstanceState.getString(STATE_PRESET))
            adminDeclined = savedInstanceState.getBoolean(STATE_ADMIN_DECLINED)
            notificationsDeclined = savedInstanceState.getBoolean(STATE_NOTIFICATIONS_DECLINED)
        }
        if (engine.state() is LockState.Active) {
            startCut(Intent(this, LockActivity::class.java))
            finishWith()
            return
        }
        edgeToEdge()
        host = FrameLayout(this)
        backgroundColor = systemPalette.background
        host.setBackgroundColor(backgroundColor)
        window.setBackgroundDrawable(null)
        setContentView(host)
        lightBars(!systemPalette.night)
        splashScreen.setOnExitAnimationListener { splash ->
            if (!animatorsEnabled || savedInstanceState != null) {
                splash.remove()
            } else {
                splash.iconView?.animate()?.alpha(0f)?.setDuration(SPLASH_ICON_MS)?.setInterpolator(LinearInterpolator())?.start()
                splash.animate().alpha(0f).setStartDelay(SPLASH_DELAY_MS).setDuration(SPLASH_EXIT_MS).setInterpolator(EXIT).withEndAction { splash.remove() }.start()
            }
        }
    }

    private fun syncBack() {
        if (Build.VERSION.SDK_INT < 33) return
        val wanted = current is UndoScreen
        val callback = backCallback
        if (wanted && callback == null) {
            val next = OnBackInvokedCallback { current?.onBack() }
            backCallback = next
            onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, next)
        } else if (!wanted && callback != null) {
            onBackInvokedDispatcher.unregisterOnBackInvokedCallback(callback)
            backCallback = null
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
        stopWatchingOverlay()
        DebugGestures.attach(this) { name -> SetupStep.entries.firstOrNull { it.name == name }?.let { showSetup(it, extra(it)) } ?: showStart(animate = true) }
        engine.syncService()
        if (engine.isAdminActive) store.adminWasActive = true
        (engine.state() as? LockState.Finished)?.let { store.finishedSeen = it.endedAt }
        route()
        BrickWidget.update(this)
        BrickWidget.refreshPreview(this)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) return
        current?.let { if (backdrop?.isRunning != true) lightBars(!it.palette.night) }
        if (current is SetupScreen) route()
    }

    override fun onPause() {
        DebugGestures.detach(this)
        BrickWidget.update(this)
        super.onPause()
    }

    override fun onStop() {
        super.onStop()
        if (engine.state() is LockState.Active) {
            if (Build.VERSION.SDK_INT >= 33) backCallback?.let { onBackInvokedDispatcher.unregisterOnBackInvokedCallback(it) }
            backCallback = null
            finishWith()
            return
        }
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
        stopWatchingOverlay()
        if (Build.VERSION.SDK_INT >= 33) backCallback?.let { onBackInvokedDispatcher.unregisterOnBackInvokedCallback(it) }
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_ADMIN) adminDeclined = resultCode != RESULT_OK && !engine.isAdminActive
        if (requestCode == REQUEST_BATTERY && resultCode != RESULT_OK && !readiness.isMet(Requirement.Battery)) readiness.skip(Requirement.Battery)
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
            startCut(Intent(this, LockActivity::class.java))
            return
        }
        if (current is UndoScreen) return
        val step = setupStep()
        if (step != null) showSetup(step, extra(step)) else showStart(animate = current != null)
    }

    private fun setupStep(): SetupStep? {
        readiness.settleOptional()
        return when (readiness.missing().firstOrNull() ?: return null) {
            Requirement.ScreenLock -> SetupStep.LockScreen
            Requirement.Admin -> when {
                adminDeclined -> SetupStep.AdminDeclined
                store.adminWasActive -> SetupStep.AdminOff
                else -> SetupStep.Admin
            }
            Requirement.Notifications -> when {
                !notificationsDeclined && !store.notificationsAsked -> SetupStep.Notifications
                canAskNotifications() -> SetupStep.NotificationsRetry
                else -> SetupStep.NotificationsDeclined
            }
            Requirement.LockScreenNotifications -> if (engine.channelHidden) SetupStep.ChannelHidden else SetupStep.NotificationsHidden
            Requirement.Background -> SetupStep.Background
            Requirement.Overlay -> SetupStep.Overlay
            Requirement.Tile -> if (readiness.canRequestTile) SetupStep.Tile else SetupStep.TileManual
            Requirement.Battery -> if (readiness.isRevived(Requirement.Battery)) SetupStep.BatteryAgain else SetupStep.Battery
        }
    }

    private fun extra(step: SetupStep): String? {
        if (step == SetupStep.Tile) return listOfNotNull(getString(R.string.setup_tile_wide).takeIf { Build.VERSION.SDK_INT >= 36 }, getString(R.string.setup_tile_move)).joinToString(" ")
        if (step.requirement != Requirement.Battery) return null
        val maker = Build.MANUFACTURER.lowercase()
        val hint = when {
            maker == "samsung" -> R.string.setup_battery_samsung
            maker == "xiaomi" || maker == "redmi" || maker == "poco" -> R.string.setup_battery_xiaomi
            else -> return null
        }
        return getString(hint, getString(R.string.app_name))
    }

    private fun canAskNotifications(): Boolean =
        Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)

    private fun showSetup(step: SetupStep, extra: String?) {
        val screen = current as? SetupScreen ?: SetupScreen(this, systemPalette, ::onSetupAction, ::onSetupSkip).also { show(it, animate = current != null) }
        screen.show(step, extra)
    }

    private fun onSetupAction(step: SetupStep) {
        when (step) {
            SetupStep.Admin, SetupStep.AdminDeclined, SetupStep.AdminOff -> requestAdmin()
            SetupStep.Notifications, SetupStep.NotificationsRetry -> askNotifications()
            SetupStep.Tile -> readiness.requestTile { added ->
                if (!added) readiness.skip(Requirement.Tile)
                route()
            }
            SetupStep.TileManual -> onSetupSkip(step)
            SetupStep.Overlay -> if (readiness.fix(this, step.requirement)) watchOverlay() else onSetupSkip(step)
            SetupStep.Battery, SetupStep.BatteryAgain -> if (!readiness.fix(this, step.requirement, REQUEST_BATTERY)) onSetupSkip(step)
            else -> if (!readiness.fix(this, step.requirement) && step.optional) onSetupSkip(step)
        }
    }

    private fun watchOverlay() {
        if (overlayWatch != null) return
        val listener = AppOpsManager.OnOpChangedListener { _, pkg ->
            if (pkg == packageName) host.postDelayed(::returnFromOverlay, OVERLAY_SETTLE_MS)
        }
        overlayWatch = listener
        getSystemService(AppOpsManager::class.java).startWatchingMode(AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW, packageName, listener)
    }

    private fun returnFromOverlay() {
        if (overlayWatch == null || !Settings.canDrawOverlays(this)) return
        stopWatchingOverlay()
        startActivity(Intent(this, MainActivity::class.java))
    }

    private fun stopWatchingOverlay() {
        val listener = overlayWatch ?: return
        overlayWatch = null
        getSystemService(AppOpsManager::class.java).stopWatchingMode(listener)
    }

    private fun onSetupSkip(step: SetupStep) {
        readiness.skip(step.requirement)
        route()
    }

    private fun showStart(animate: Boolean) {
        if (current is StartScreen) return
        val minutes = restoredMinutes.takeIf { it > 0 } ?: (store.lastDurationMs / 60_000L).toInt()
        val preset = restoredPreset ?: store.lastPreset
        restoredMinutes = 0
        restoredPreset = null
        show(StartScreen(this, systemPalette, minutes, preset, Copy.afterLock(this, engine.interruptions(), store.finished(), onStart = true), ::onLock), animate)
    }

    private fun onLock(minutes: Int, preset: Preset) {
        store.lastDurationMs = minutes * 60_000L
        store.lastPreset = preset
        BrickWidget.update(this)
        BrickWidget.refreshPreview(this)
        if (!engine.canStart) {
            route()
            return
        }
        show(UndoScreen(this, minutes, preset, onCancel = {
            showStart(animate = true)
            (current as? StartScreen)?.fromUndo = true
        }, onElapsed = ::startLock, lead = if (animatorsEnabled) ENTER_DELAY_MS else 0L), animate = true)
    }

    private fun startLock() {
        if (current !is UndoScreen) return
        if (!engine.start(store.lastDurationMs, store.lastPreset)) {
            showStart(animate = true)
            return
        }
        startCut(Intent(this, LockActivity::class.java).putExtra(LockActivity.EXTRA_LOCK, true))
    }

    private fun show(screen: Screen, animate: Boolean) {
        val old = current
        old?.onLeave()
        current = screen
        syncBack()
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
        val handed = old.primary?.takeIf { old.alpha == 1f && it.alpha == 1f && screen.primary != null }
        val taking = screen.primary?.takeIf { handed != null }
        old.parts(old.primary).plus(old).forEach { it.animate().cancel() }
        old.parts(handed).forEachIndexed { i, view ->
            view.animate().alpha(0f).setStartDelay(0L).setDuration(EXIT_MS).setInterpolator(EXIT).withEndAction(if (i > 0) null else Runnable {
                if (taking != null && handed != null && current === screen) {
                    taking.alpha = 1f
                    taking.continueFrom(handed)
                }
                host.removeView(old)
            }).start()
        }
        taking?.alpha = 0f
        screen.parts(taking).forEachIndexed { i, view ->
            view.alpha = 0f
            view.animate().alpha(1f).setStartDelay(ENTER_DELAY_MS).setDuration(SCREEN_MS).setInterpolator(ENTER).withEndAction(if (i > 0) null else Runnable { screen.onShown() }).start()
        }
        val from = backgroundColor
        if (from != target) {
            var flipped = false
            backdrop = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = SCREEN_MS
                startDelay = ENTER_DELAY_MS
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
        readiness.fix(this, Requirement.Admin, REQUEST_ADMIN)
    }

    private fun askNotifications() {
        store.notificationsAsked = true
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_NOTIFICATIONS)
        } else {
            readiness.fix(this, Requirement.Notifications)
        }
    }

    private companion object {
        const val REQUEST_ADMIN = 1
        const val REQUEST_NOTIFICATIONS = 2
        const val REQUEST_BATTERY = 3
        const val STATE_MINUTES = "minutes"
        const val STATE_PRESET = "preset"
        const val STATE_ADMIN_DECLINED = "admin_declined"
        const val STATE_NOTIFICATIONS_DECLINED = "notifications_declined"
        const val SCREEN_MS = 260L
        const val EXIT_MS = 140L
        const val ENTER_DELAY_MS = EXIT_MS
        const val OVERLAY_SETTLE_MS = 300L
        const val SPLASH_EXIT_MS = 200L
        const val SPLASH_ICON_MS = 100L
        const val SPLASH_DELAY_MS = 60L
        val ENTER = PathInterpolator(0.32f, 0.72f, 0f, 1f)
        val EXIT = PathInterpolator(0.4f, 0f, 1f, 1f)
    }
}
