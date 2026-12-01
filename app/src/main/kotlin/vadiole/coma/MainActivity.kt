package vadiole.coma

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.AppOpsManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Parcelable
import android.provider.Settings
import android.util.SparseArray
import android.view.View
import android.view.WindowManager
import android.view.animation.LinearInterpolator
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import vadiole.coma.session.LockPlan
import vadiole.coma.session.LockState
import vadiole.coma.session.Pending
import vadiole.coma.session.Preset
import vadiole.coma.session.Presets
import vadiole.coma.session.Requirement
import vadiole.coma.session.Route as Entry
import vadiole.coma.session.SessionNotification
import vadiole.coma.session.SessionStore
import vadiole.coma.ui.FullScreenTimerSheet
import vadiole.coma.ui.KeepRunningSheet
import vadiole.coma.ui.LockHost
import vadiole.coma.ui.SettingsScreen
import vadiole.coma.ui.SetupScreen
import vadiole.coma.ui.StartScreen
import vadiole.coma.ui.UndoScreen
import vadiole.coma.ui.WelcomeScreen
import vadiole.coma.ui.common.Back
import vadiole.coma.ui.common.Colors
import vadiole.coma.ui.common.Destination
import vadiole.coma.ui.common.Maker
import vadiole.coma.ui.common.Motion
import vadiole.coma.ui.common.Nav
import vadiole.coma.ui.common.Route
import vadiole.coma.ui.common.animatorsEnabled
import vadiole.coma.ui.common.copy
import vadiole.coma.ui.common.edgeToEdge
import vadiole.coma.ui.common.formatDuration
import vadiole.coma.ui.common.formatEnd
import vadiole.coma.ui.common.windowColors
import vadiole.coma.widget.ComaWidget
import vadiole.coma.widget.WidgetViews
import java.time.ZoneId

enum class Screens(val requirement: Requirement? = null) : Route {
    Welcome,
    Start,
    Settings,
    Undo,
    ScreenLock(Requirement.ScreenLock),
    Admin(Requirement.Admin),
    Notifications(Requirement.Notifications),
    LockScreen(Requirement.LockScreenNotifications),
    Background(Requirement.Background),
    KeepRunning,
    FullScreenTimer,
    ;

    companion object {
        fun of(requirement: Requirement): Screens = entries.first { it.requirement == requirement }
    }
}

class MainActivity : Activity(), SessionStore.Listener, StartScreen.Actions, SettingsScreen.Actions, KeepRunningSheet.Actions {
    private val engine get() = ComaApp.engine
    private val store get() = engine.store
    private val readiness get() = engine.readiness
    private lateinit var colors: Colors
    private lateinit var root: FrameLayout
    private lateinit var container: FrameLayout
    private lateinit var nav: Nav
    private lateinit var back: Back
    private var lock: LockHost? = null
    private var leavingLock: View? = null
    private var savedLock: Bundle? = null
    private var recents: Boolean? = null
    private var splashLock: Boolean? = null
    private var start: StartScreen? = null
    private var plan: List<Requirement> = emptyList()
    private var planOnly = false
    private var draftMinutes = 0
    private var draftPreset: Preset? = null
    private var setupPlan: LockPlan? = null
    private var routing = false
    private var committing = false
    private var visible = false
    private var resumed = false
    private var entered = false
    private var overlayAsked = false
    private var overlayWatch: AppOpsManager.OnOpChangedListener? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            plan = savedInstanceState.getStringArrayList(STATE_PLAN).orEmpty().mapNotNull { name -> Requirement.entries.firstOrNull { it.name == name } }
            planOnly = savedInstanceState.getBoolean(STATE_PLAN_ONLY)
            draftMinutes = savedInstanceState.getInt(STATE_MINUTES)
            draftPreset = Presets.find(savedInstanceState.getString(STATE_PRESET))
            overlayAsked = savedInstanceState.getBoolean(STATE_OVERLAY)
            setupPlan = LockPlan.decode(savedInstanceState.getString(STATE_SETUP_PLAN))
        }
        colors = Colors.of(this)
        edgeToEdge(colors)
        container = object : FrameLayout(this) {
            override fun dispatchSaveInstanceState(container: SparseArray<Parcelable>) = Unit

            override fun dispatchRestoreInstanceState(container: SparseArray<Parcelable>) = Unit
        }
        root = object : FrameLayout(this) {
            override fun dispatchSaveInstanceState(container: SparseArray<Parcelable>) = Unit

            override fun dispatchRestoreInstanceState(container: SparseArray<Parcelable>) = Unit
        }
        root.addView(container, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        setContentView(root)
        nav = Nav(container, Screens.entries, ::create)
        back = Back(this, nav) { lock == null }
        nav.onChange = ::changed
        savedLock = savedInstanceState?.getBundle(STATE_LOCK)
        val restored = !engine.route().showsLock && savedInstanceState?.getBundle(STATE_NAV)?.let(nav::restore) ?: false
        if (!restored) route()
        if (animatorsEnabled && savedInstanceState == null && !intent.getBooleanExtra(EXTRA_FROM_LOCK, false)) {
            splashScreen.setOnExitAnimationListener { splash ->
                splash.iconView?.animate()?.alpha(0f)?.setDuration(SPLASH_ICON_MS)?.setInterpolator(LinearInterpolator())?.start()
                splash.animate().alpha(0f).setStartDelay(SPLASH_DELAY_MS).setDuration(SPLASH_EXIT_MS).setInterpolator(EXIT).withEndAction { splash.remove() }.start()
            }
        }
        if (savedInstanceState == null) openFromIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        route()
        openFromIntent(intent)
    }

    private fun openFromIntent(intent: Intent) {
        lock?.open(intent)
        val guide = intent.getBooleanExtra(SessionNotification.EXTRA_GUIDE, false)
        val plan = LockPlan.decode(intent.getStringExtra(WidgetViews.EXTRA_PLAN))
        intent.removeExtra(SessionNotification.EXTRA_GUIDE)
        intent.removeExtra(WidgetViews.EXTRA_PLAN)
        intent.data = null
        if (engine.route() !is Entry.Start) return
        when {
            plan != null -> {
                nav.popToRoot()
                lock(plan, store.lastPreset)
            }
            guide && nav.current()?.route != Screens.KeepRunning -> {
                nav.popToRoot()
                nav.push(Screens.KeepRunning)
            }
        }
    }

    private fun create(route: Route): Destination = when (route) {
        Screens.Welcome -> WelcomeScreen(this, colors) {
            nav.push(Screens.Start, clear = true)
            engine.welcomeDone()
        }
        Screens.Settings -> SettingsScreen(this, colors, this)
        Screens.Undo -> UndoScreen(this, colors, pending(), { nav.isBacking }, onCancel = { nav.popToRoot() }, onDone = ::commit)
        Screens.KeepRunning -> KeepRunningSheet(this, colors, this)
        Screens.FullScreenTimer -> FullScreenTimerSheet(this, colors, readiness.overlayRestricted, ::openAppInfo, ::enableFullScreenTimer)
        Screens.Start -> {
            val info = engine.startInfo()
            val minutes = draftMinutes.takeIf { it > 0 } ?: (info.durationMs / 60_000L).toInt()
            StartScreen(this, colors, minutes, draftPreset ?: info.preset, this).also { start = it }
        }
        else -> setup((route as Screens).requirement!!)
    }

    private fun pending(): Pending =
        (engine.route() as? Entry.Undo)?.pending ?: Pending(LockPlan.For(store.lastDurationMs), store.lastPreset, store.lastDurationMs, 0L, 0L, 0L)

    private fun setup(requirement: Requirement): SetupScreen {
        val at = plan.indexOf(requirement)
        val count = if (plan.size > 1 && at >= 0) getString(R.string.step_count, at + 1, plan.size) else null
        return SetupScreen(
            this,
            colors,
            requirement,
            count,
            setupPlan?.let { (it.durationAt(System.currentTimeMillis(), ZoneId.systemDefault()) / 60_000L).toInt() } ?: minutes(),
            onBack = { nav.pop() },
            onPrimary = { fix(requirement) },
            onSkip = { nav.popToRoot() },
            onLink = ::visit,
        )
    }

    private fun changed() {
        back.update()
        recents()
        if (!routing && !committing && nav.current()?.route != Screens.Undo) engine.disarm()
    }

    override fun onSessionChanged() = route()

    private fun route() {
        if (!::nav.isInitialized) return
        routing = true
        try {
            val entry = engine.route()
            if (entry.showsLock) {
                showLock()
                recents()
                return
            }
            hideLock()
            val root = nav.routes().firstOrNull()
            val top = nav.current()?.route
            when (entry) {
                is Entry.Lock, is Entry.Ended -> Unit
                Entry.Welcome -> if (root != Screens.Welcome) nav.setRoot(Screens.Welcome)
                is Entry.Start -> when {
                    root != Screens.Start -> nav.setRoot(Screens.Start)
                    top == Screens.Undo -> nav.popToRoot()
                    else -> advanceSetup()
                }
                is Entry.Undo -> {
                    if (root != Screens.Start) nav.setRoot(Screens.Start)
                    if (nav.current()?.route != Screens.Undo) nav.push(Screens.Undo, keepRoot = true)
                }
            }
        } finally {
            routing = false
        }
        nav.refresh()
    }

    private fun showLock() {
        val current = lock
        if (current != null && !current.gone) return
        if (current != null) {
            current.release()
            root.removeView(current.view)
        }
        leavingLock?.let {
            it.animate().cancel()
            root.removeView(it)
        }
        leavingLock = null
        val host = LockHost(this, savedLock, overKeyguard = false, onExit = ::route, onFinished = ::route)
        savedLock = null
        lock = host
        root.addView(host.view, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        back.update()
        recents()
        splash(true)
        val cover = {
            container.visibility = View.INVISIBLE
            val routes = nav.routes()
            if (lock === host && routes.isNotEmpty() && (routes.first() != Screens.Start || nav.canPop())) nav.setRoot(Screens.Start)
        }
        if (animatorsEnabled && entered && root.isLaidOut) {
            host.view.alpha = 0f
            var dark = false
            host.view.animate().alpha(1f).setDuration(LOCK_IN_MS).setInterpolator(Motion.fade).withLayer()
                .setUpdateListener {
                    if (!dark && host.view.alpha >= 0.5f) {
                        dark = true
                        windowColors(host.colors)
                    }
                }
                .withEndAction {
                    host.view.animate().setUpdateListener(null)
                    if (!dark) windowColors(host.colors)
                    cover()
                }.start()
        } else {
            windowColors(host.colors)
            cover()
        }
        if (resumed) host.resume(sync = !committing)
        if (committing) host.lockSoon(handOff = true)
    }

    private fun hideLock() {
        val host = lock ?: return
        if (!visible || !entered && host.ended) return
        host.release()
        lock = null
        container.visibility = View.VISIBLE
        back.update()
        recents()
        splash(false)
        val view = host.view
        if (!animatorsEnabled || !root.isLaidOut || !entered) {
            root.removeView(view)
            windowColors(colors)
            return
        }
        leavingLock = view
        var light = false
        view.animate().alpha(0f).setDuration(LOCK_OUT_MS).setInterpolator(Motion.fade).withLayer()
            .setUpdateListener {
                if (!light && view.alpha < 0.5f) {
                    light = true
                    windowColors(colors)
                }
            }
            .withEndAction {
                if (!light) windowColors(colors)
                root.removeView(view)
                if (leavingLock === view) leavingLock = null
            }.start()
    }

    private fun recents() {
        val enabled = (lock == null || engine.route() is Entry.Ended) && nav.current()?.route != Screens.Undo
        if (enabled == recents) return
        recents = enabled
        if (Build.VERSION.SDK_INT >= 33) {
            setRecentsScreenshotEnabled(enabled)
        } else if (enabled) {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    private fun splash(locked: Boolean) {
        if (locked == splashLock) return
        splashLock = locked
        splashScreen.setSplashScreenTheme(if (locked) R.style.Theme_Coma_LockSplash else Resources.ID_NULL)
    }

    private fun advanceSetup() {
        val requirement = (nav.current()?.route as? Screens)?.requirement ?: return
        if (!readiness.isMet(requirement)) return
        val next = plan.drop(plan.indexOf(requirement) + 1).firstOrNull { !readiness.isMet(it) }
        when {
            next != null -> nav.push(Screens.of(next))
            planOnly -> {
                engine.dismissCard()
                nav.popToRoot()
            }
            else -> arm(setupPlan ?: LockPlan.For(minutes() * 60_000L), start?.preset ?: store.lastPreset)
        }
    }

    private fun minutes(): Int = start?.minutes ?: (store.lastDurationMs / 60_000L).toInt()

    private fun startSetup(missing: List<Requirement>, only: Boolean, lockPlan: LockPlan? = null) {
        plan = missing
        setupPlan = lockPlan
        planOnly = only
        nav.push(Screens.of(missing.first()))
    }

    private fun arm(lockPlan: LockPlan, preset: Preset) {
        val durationMs = lockPlan.durationAt(System.currentTimeMillis(), ZoneId.systemDefault())
        if (engine.arm(lockPlan, preset, UndoScreen.windowMs(this, durationMs, preset)) == null && !engine.isLockRunning) {
            nav.popToRoot()
            val notice = getString(R.string.start_notice_soon, formatDuration(this, Tuning.MIN_DURATION_MS), formatEnd(this, System.currentTimeMillis() + durationMs))
            container.post { start?.showNotice(notice) }
            return
        }
        route()
    }

    private fun commit() {
        if (!visible) {
            engine.disarm()
            route()
            return
        }
        committing = true
        val started = try {
            engine.commit()
        } finally {
            committing = false
        }
        if (!started) route()
    }

    private fun fix(requirement: Requirement) {
        when (requirement) {
            Requirement.Admin -> readiness.fix(this, requirement, REQUEST_ADMIN)
            Requirement.Notifications -> {
                val ask = Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
                    (!store.notificationsAsked || shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))
                if (ask) {
                    store.notificationsAsked = true
                    requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_NOTIFICATIONS)
                } else {
                    readiness.fix(this, requirement)
                }
            }
            else -> readiness.fix(this, requirement)
        }
    }

    override fun lock(minutes: Int, preset: Preset) = lock(LockPlan.For(minutes * 60_000L), preset)

    private fun lock(lockPlan: LockPlan, preset: Preset) {
        val setup = engine.startInfo().setup
        if (setup.isNotEmpty()) startSetup(setup, only = false, lockPlan = lockPlan) else arm(lockPlan, preset)
    }

    override fun settings() = nav.push(Screens.Settings)

    override fun allowLocking() {
        val setup = engine.startInfo().setup
        if (setup.isEmpty()) engine.dismissCard() else startSetup(setup, only = true)
    }

    override fun keepRunning() = nav.push(Screens.KeepRunning)

    override fun fullScreenTimer() = nav.push(Screens.FullScreenTimer)

    override fun back() {
        nav.pop()
    }

    override fun fullScreenTimer(on: Boolean) {
        if (on && !engine.canShowLock) nav.push(Screens.FullScreenTimer) else engine.setFullScreenTimer(on)
        nav.refresh()
    }

    private fun enableFullScreenTimer() {
        nav.pop()
        overlayAsked = true
        if (engine.setFullScreenTimer(true)) openOverlaySettings() else noticeOverlay()
    }

    private fun noticeOverlay() {
        if (!overlayAsked || !engine.fullScreenTimer) return
        overlayAsked = false
        container.postDelayed({ start?.showNotice(R.string.start_notice_overlay) }, NOTICE_DELAY_MS)
    }

    private fun openOverlaySettings() {
        try {
            startActivity(engine.overlaySettings())
            watchOverlay()
        } catch (_: ActivityNotFoundException) {
            readiness.fix(this, Requirement.Overlay)
        }
    }

    override fun uninstall() = openAppInfo()

    private fun openAppInfo() {
        try {
            startActivity(engine.appInfo())
        } catch (_: ActivityNotFoundException) {
            startActivity(Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS))
        }
    }

    override fun visit(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: ActivityNotFoundException) {
            copy(url)
        }
    }

    override fun feedback() {
        val subject = Uri.encode(getString(R.string.settings_feedback_subject))
        val model = if (Build.MODEL.startsWith(Build.MANUFACTURER, ignoreCase = true)) Build.MODEL else "${Build.MANUFACTURER} ${Build.MODEL}"
        val info = "${getString(R.string.app_name)} ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\nAndroid ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\n$model"
        val body = Uri.encode("$FEEDBACK_DIVIDER\n$info\n$FEEDBACK_DIVIDER\n\n")
        try {
            startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${SettingsScreen.EMAIL}?subject=$subject&body=$body")))
        } catch (_: ActivityNotFoundException) {
            copy(SettingsScreen.EMAIL)
        }
    }

    override fun allowBackground() {
        readiness.fix(this, Requirement.Battery, REQUEST_BATTERY)
    }

    override fun open(maker: Maker) {
        try {
            startActivity(maker.openIntent(this))
        } catch (_: ActivityNotFoundException) {
            readiness.fix(this, Requirement.Background)
        }
    }

    override fun link(url: String) = visit(url)

    override fun finishGuide(manual: Boolean) {
        nav.pop()
        container.postDelayed({
            engine.dismissCard()
            if (!manual) start?.showNotice(R.string.start_notice_background)
        }, NOTICE_DELAY_MS)
    }

    private fun watchOverlay() {
        if (overlayWatch != null) return
        val listener = AppOpsManager.OnOpChangedListener { _, pkg ->
            if (pkg == packageName) container.postDelayed(::returnFromOverlay, OVERLAY_SETTLE_MS)
        }
        overlayWatch = listener
        getSystemService(AppOpsManager::class.java).startWatchingMode(AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW, packageName, listener)
    }

    private fun returnFromOverlay() {
        if (overlayWatch == null || !Settings.canDrawOverlays(this)) return
        stopWatchingOverlay()
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT))
    }

    private fun stopWatchingOverlay() {
        val listener = overlayWatch ?: return
        overlayWatch = null
        getSystemService(AppOpsManager::class.java).stopWatchingMode(listener)
    }

    override fun onResume() {
        super.onResume()
        resumed = true
        stopWatchingOverlay()
        store.addListener(this)
        DebugGestures.attach(this, ::debugStep)
        engine.syncService()
        if (engine.isAdminActive && !store.welcomeKnown) store.adminWasActive = true
        (engine.state() as? LockState.Finished)?.let { store.finishedSeen = it.endedAt }
        engine.markOfferDone()
        route()
        lock?.resume(sync = false)
        noticeOverlay()
        ComaWidget.update(this)
    }

    override fun onPause() {
        resumed = false
        lock?.let {
            if (!it.gone && !engine.isInteractive && engine.canShowLock) engine.showLock(onScreen = true)
            it.pause()
        }
        store.removeListener(this)
        DebugGestures.detach(this)
        ComaWidget.update(this)
        super.onPause()
    }

    override fun onStart() {
        super.onStart()
        visible = true
    }

    override fun onStop() {
        super.onStop()
        visible = false
        entered = false
        ComaWidget.refreshPreview(this)
        if (!::nav.isInitialized) return
        lock?.let {
            it.stop(isChangingConfigurations)
            if (!isChangingConfigurations && !it.gone && (engine.keyguardUp || engine.lockScreenVisible)) moveTaskToBack(true)
            return
        }
        if (!isChangingConfigurations && nav.current()?.route == Screens.Undo) {
            engine.disarm()
            nav.popToRoot()
        }
    }

    override fun onDestroy() {
        lock?.release()
        stopWatchingOverlay()
        super.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (!::nav.isInitialized) return
        outState.putBundle(STATE_NAV, nav.save())
        lock?.takeIf { !it.gone }?.let { outState.putBundle(STATE_LOCK, it.save()) }
        outState.putStringArrayList(STATE_PLAN, ArrayList(plan.map { it.name }))
        outState.putBoolean(STATE_PLAN_ONLY, planOnly)
        outState.putBoolean(STATE_OVERLAY, overlayAsked)
        outState.putString(STATE_SETUP_PLAN, setupPlan?.encode())
        start?.let {
            outState.putInt(STATE_MINUTES, it.minutes)
            outState.putString(STATE_PRESET, it.preset.id)
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        route()
        if (requestCode == REQUEST_BATTERY) (nav.current() as? KeepRunningSheet)?.returned()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_NOTIFICATIONS) route()
    }

    override fun onEnterAnimationComplete() {
        super.onEnterAnimationComplete()
        entered = true
        route()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) entered = true
        if (hasFocus) route()
        lock?.focus(hasFocus)
    }

    @SuppressLint("GestureBackNavigation")
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        val popped = ::nav.isInitialized && (lock?.pop() ?: nav.pop())
        @Suppress("DEPRECATION")
        if (!popped) super.onBackPressed()
    }

    private fun debugStep(name: String) {
        if (name.startsWith(DEBUG_MAKER)) {
            Maker.current = Maker.entries.firstOrNull { it.name.equals(name.removePrefix(DEBUG_MAKER), ignoreCase = true) } ?: Maker.current
            recreate()
            return
        }
        val requirement = Requirement.entries.firstOrNull { it.name == name && it.blocking }
        when {
            requirement != null -> {
                plan = Requirement.entries.filter { it.blocking }
                planOnly = true
                nav.push(Screens.of(requirement))
            }
            name == Screens.KeepRunning.name -> nav.push(Screens.KeepRunning)
            name == Screens.FullScreenTimer.name -> nav.push(Screens.FullScreenTimer)
            name == Screens.Settings.name -> nav.push(Screens.Settings)
            else -> nav.popToRoot()
        }
    }

    companion object {
        const val EXTRA_FROM_LOCK = "vadiole.coma.extra.FROM_LOCK"
        private const val REQUEST_ADMIN = 1
        private const val REQUEST_NOTIFICATIONS = 2
        private const val REQUEST_BATTERY = 3
        private const val STATE_NAV = "nav"
        private const val STATE_LOCK = "lock"
        private const val STATE_PLAN = "plan"
        private const val STATE_PLAN_ONLY = "plan_only"
        private const val STATE_MINUTES = "minutes"
        private const val STATE_PRESET = "preset"
        private const val STATE_OVERLAY = "overlay"
        private const val STATE_SETUP_PLAN = "setup_plan"
        private const val DEBUG_MAKER = "maker:"
        private const val OVERLAY_SETTLE_MS = 300L
        private const val NOTICE_DELAY_MS = 250L
        private const val FEEDBACK_DIVIDER = "— — — — — — — —"
        private const val LOCK_IN_MS = 200L
        private const val LOCK_OUT_MS = 300L
        private const val SPLASH_EXIT_MS = 200L
        private const val SPLASH_ICON_MS = 100L
        private const val SPLASH_DELAY_MS = 60L
        private val EXIT = PathInterpolator(0.4f, 0f, 1f, 1f)
    }
}
