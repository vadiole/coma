package vadiole.coma.session

import android.app.Activity
import android.app.ActivityManager
import android.app.AlarmManager
import android.app.Notification
import android.app.KeyguardManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import vadiole.coma.Tuning
import vadiole.coma.ui.LockActivity
import vadiole.coma.ui.MainActivity
import java.time.DateTimeException
import java.time.ZoneId

class SessionEngine(private val context: Context, val store: SessionStore) {
    private val policy = context.getSystemService(DevicePolicyManager::class.java)
    private val keyguard = context.getSystemService(KeyguardManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val activities = context.getSystemService(ActivityManager::class.java)
    private val power = context.getSystemService(PowerManager::class.java)
    private val wake = PendingIntent.getBroadcast(
        context,
        1,
        Intent(context, EventReceiver::class.java).setAction(EventReceiver.ACTION_TICK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
    val admin = ComponentName(context, AdminReceiver::class.java)
    val readiness by lazy { Readiness(context, this) }
    private val handler = Handler(Looper.getMainLooper())
    private var lastLock = Long.MIN_VALUE / 2
    private var retryPresent = false
    private val retry = Runnable {
        val present = retryPresent
        retryPresent = false
        enforce(present && !isDeviceLocked)
    }
    private var pending: Pending? = null
    var lockScreenVisible = false

    val isAdminActive: Boolean get() = policy.isAdminActive(admin)
    val isLockScreenSecure: Boolean get() = keyguard.isDeviceSecure
    val isKeyguardLocked: Boolean get() = keyguard.isKeyguardLocked
    val isDeviceLocked: Boolean get() = keyguard.isDeviceLocked
    val isInteractive: Boolean get() = power.isInteractive
    val keyguardUp: Boolean get() = keyguard.isKeyguardLocked || !power.isInteractive
    val sinceLockMs: Long get() = SystemClock.elapsedRealtime() - lastLock
    val appNotificationsEnabled: Boolean get() = notifications.areNotificationsEnabled()
    val notificationsEnabled: Boolean
        get() = appNotificationsEnabled &&
            notifications.getNotificationChannel(SessionNotification.CHANNEL_ID)?.importance != NotificationManager.IMPORTANCE_NONE
    val channelHidden: Boolean
        get() {
            val channel = notifications.getNotificationChannel(SessionNotification.CHANNEL_ID) ?: return false
            return channel.lockscreenVisibility == Notification.VISIBILITY_SECRET ||
                channel.importance == NotificationManager.IMPORTANCE_MIN ||
                channel.importance == NotificationManager.IMPORTANCE_LOW && secure(LOCK_SCREEN_SHOW_SILENT) == 0
        }
    val notificationsHidden: Boolean get() = channelHidden || secure(LOCK_SCREEN_SHOW_NOTIFICATIONS) == 0
    val isBackgroundRestricted: Boolean get() = activities.isBackgroundRestricted
    val canStart: Boolean get() = isAdminActive && isLockScreenSecure && notificationsEnabled && !notificationsHidden && !isBackgroundRestricted

    private fun secure(key: String) = Settings.Secure.getInt(context.contentResolver, key, 1)

    fun now() = Clock(
        wall = System.currentTimeMillis(),
        elapsed = SystemClock.elapsedRealtime(),
        bootCount = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1),
        network = networkTime(),
    )

    fun recordCrash() {
        val now = now()
        store.recordCrash(now.bootCount, now.elapsed)
        val session = store.read() ?: return
        if (CrashGuard.tripped(store.crashes(now.bootCount), now.elapsed)) {
            store.clearCrashes()
            finish(session, EndReason.Fault, now.wall, now, notify = false)
        }
    }

    private fun networkTime(): Long? {
        if (Build.VERSION.SDK_INT < 33) return null
        return try {
            SystemClock.currentNetworkTimeClock().millis()
        } catch (_: DateTimeException) {
            null
        }
    }

    fun state(): LockState = settle()?.state ?: store.finished() ?: LockState.Idle

    fun resolved(): Resolved? = settle()

    fun route(): Route {
        val now = SystemClock.elapsedRealtime()
        pending?.takeIf { it.isStale(now) }?.let { pending = null }
        return Route.of(state(), pending, welcomed) { startInfo() }
    }

    val welcomed: Boolean get() = store.welcomed || store.lockCount > 0 || store.adminWasActive

    fun welcomeDone() {
        store.welcomed = true
    }

    fun startInfo(): StartInfo {
        val finished = store.finished()?.takeIf { !it.needsDone }
        return StartInfo(
            totalMs = store.totalMs,
            lockCount = store.lockCount,
            gain = store.gain,
            card = StartCard.pick(
                finished,
                store.interruptions,
                StartCard.offerDue(store.lockCount, store.offerDone, fullScreenTimer, store.offerDismissedAt),
                offerAgain = store.offerDismissedAt >= 0,
            ),
            setup = readiness.missing(),
            durationMs = store.lastDurationMs,
            preset = store.lastPreset,
            strict = store.strictLocks,
            fullScreenTimer = fullScreenTimer,
        )
    }

    val hasGain: Boolean get() = store.gain != null

    fun consumeGain(): Gain? = store.takeGain()

    fun retireOffer() {
        if (fullScreenTimer) store.offerDone = true
    }

    fun dismissCard() {
        val finished = store.finished()
        if (finished != null && !finished.needsDone) store.acknowledge()
        if (store.interruptions.isNotEmpty()) {
            store.interruptions = emptyList()
            store.notifyListeners()
        }
        SessionNotification.cancelNotice(context)
    }

    fun dismissOffer() {
        if (store.offerDismissedAt >= 0) store.offerDone = true else store.offerDismissedAt = store.lockCount
    }

    fun acknowledge(): LockState.Finished? {
        if (store.finished()?.needsDone != true) return null
        val finished = store.acknowledge() ?: return null
        SessionNotification.cancelEnded(context)
        Log.i(TAG, "end acknowledged, ${finished.keptMs / 1000}s added")
        return finished
    }

    fun onEndShown() {
        SessionNotification.cancelEnded(context)
    }

    fun onEndHidden() {
        val finished = store.finished()?.takeIf { it.needsDone } ?: return
        if (!lockScreenVisible) SessionNotification.postEnded(context, finished)
    }

    val strict: Boolean get() = store.strictLocks

    fun setStrict(on: Boolean): Boolean {
        if (isLockRunning) return false
        store.strictLocks = on
        return true
    }

    val fullScreenTimer: Boolean get() = store.fullScreenTimerWanted && canShowLock

    fun setFullScreenTimer(on: Boolean): Boolean {
        store.fullScreenTimerWanted = on
        if (on) store.offerDone = true
        return on && !canShowLock
    }

    private val packageUri get() = Uri.fromParts("package", context.packageName, null)

    fun overlaySettings(): Intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, packageUri)

    val isLockRunning: Boolean get() = pending != null || settle() != null

    fun arm(plan: LockPlan, preset: Preset, windowMs: Long = -1L): Pending? {
        if (settle() != null) return null
        val wall = System.currentTimeMillis()
        val durationMs = plan.durationAt(wall, ZoneId.systemDefault())
        if (durationMs < Tuning.MIN_DURATION_MS) return null
        acknowledge()
        val window = if (windowMs >= 0) windowMs else UndoWindow.windowMs(durationMs, preset)
        val armed = Pending(plan, preset, durationMs, wall + window + durationMs, SystemClock.elapsedRealtime(), window)
        pending = armed
        store.notifyListeners()
        return armed
    }

    fun disarm() {
        if (pending == null) return
        pending = null
        store.notifyListeners()
    }

    fun commit(): Boolean {
        val armed = pending ?: return false
        pending = null
        return start(armed.plan, armed.preset, armed)
    }

    private fun start(plan: LockPlan, preset: Preset, armed: Pending): Boolean {
        if (!canStart || settle() != null) return false
        val now = now()
        val durationMs = plan.durationAt(now.wall, ZoneId.systemDefault())
        if (durationMs > armed.durationMs) return false
        val minimum = (Tuning.MIN_DURATION_MS - armed.windowMs - ARM_MARGIN_MS).coerceAtLeast(1L)
        val session = Session.start(now, durationMs, preset.id, minDurationMs = minimum, strict = store.strictLocks) ?: return false
        acknowledge()
        pending = null
        store.clearCrashes()
        store.interruptions = emptyList()
        store.lastPlan = plan
        store.lastPreset = preset
        if (plan is LockPlan.For) store.lastDurationMs = durationMs
        SessionNotification.cancelNotice(context)
        SessionNotification.cancelEnded(context)
        store.write(session, notify = true)
        Log.i(TAG, "started ${preset.id} for ${durationMs / 1000}s, strict ${session.strict}")
        return true
    }

    fun requestEnd(): Boolean {
        val resolved = settle() ?: return false
        val next = resolved.requestEnd() ?: return false
        store.write(next, notify = true)
        Log.i(TAG, "ending early after the wait")
        if (resolved.state is LockState.Paused) enforce()
        return true
    }

    fun onAdminDisabled() {
        if (store.read() != null) end(EndReason.Admin)
    }

    fun appInfo(): Intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)

    private fun showEnd() {
        if (!fullScreenTimer) return
        launch(if (keyguardUp) LockActivity::class.java else MainActivity::class.java, "end screen")
    }

    private fun launch(target: Class<out Activity>, what: String) {
        try {
            context.startActivity(Intent(context, target).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION))
        } catch (e: RuntimeException) {
            Log.w(TAG, "$what launch refused", e)
        }
    }

    fun onLockEnded() {
        val finished = store.finished() ?: return
        if (!finished.needsDone) {
            SessionNotification.cancelEnded(context)
            SessionNotification.postNotice(context)
            return
        }
        if (lockScreenVisible) {
            SessionNotification.cancelEnded(context)
            return
        }
        SessionNotification.postEnded(context, finished)
        showEnd()
    }

    fun reservation(): Resolved? {
        val reserved = settle()?.reserve() ?: return null
        val rules = Presets.find(reserved.presetId)?.rules ?: return null
        return reserved.resolve(now(), rules)
    }

    fun reserve(reservation: Resolved) {
        if (settle()?.state !is LockState.Locked) return
        store.write(reservation.session, notify = true)
        Log.i(TAG, "pause reserved")
        if (!isKeyguardLocked) enforce()
    }

    fun lockAgain() {
        val next = settle()?.lockAgain() ?: return
        store.write(next, notify = true)
        Log.i(TAG, "locked again early")
        enforce()
    }

    fun recordExits() {
        val session = store.read()
        if (session != null) {
            val now = System.currentTimeMillis()
            val exits = try {
                activities.getHistoricalProcessExitReasons(context.packageName, 0, MAX_EXITS).map {
                    Exit(it.timestamp, it.processStateSummary?.decodeToString())
                }
            } catch (e: RuntimeException) {
                Log.w(TAG, "exit records unavailable", e)
                emptyList()
            }
            val found = Interruptions.find(exits, store.exitsSeenUntil, session.startEndWall, session.endWall, now, wasForceStopped())
            exits.maxOfOrNull { it.at }?.let { store.exitsSeenUntil = maxOf(store.exitsSeenUntil, it) }
            if (found != null) {
                Log.i(TAG, "interrupted at ${found.at} for ${found.durationMs / 1000}s, force stopped ${found.forceStopped}")
                store.interruptions += found
                if (found.forceStopped) end(EndReason.Stopped, found.at)
            }
        }
        markProcess()
    }

    fun markProcess() {
        val summary = store.read()?.let { Interruptions.summary(it.startEndWall) }.orEmpty()
        try {
            activities.setProcessStateSummary(summary.encodeToByteArray())
        } catch (e: RuntimeException) {
            Log.w(TAG, "process summary refused", e)
        }
    }

    private fun wasForceStopped(): Boolean {
        if (Build.VERSION.SDK_INT < 35) return false
        return try {
            activities.getHistoricalProcessStartReasons(1).firstOrNull()?.wasForceStopped() == true
        } catch (e: RuntimeException) {
            Log.w(TAG, "start records unavailable", e)
            false
        }
    }

    fun checkpoint() {
        val resolved = settle() ?: return
        store.write(resolved.session, notify = false)
    }

    fun enforce(present: Boolean = false) {
        val resolved = settle() ?: return
        if (!present && isDeviceLocked) return
        when (val action = resolved.unlocked(present)) {
            Enforcement.Stay -> Unit
            Enforcement.Lock -> {
                Log.i(TAG, if (present) "unlocked outside a pause, locking" else "open outside a pause, locking")
                showLock()
                lockNow(present)
            }
            is Enforcement.Begin -> {
                store.write(action.session, notify = true)
                Log.i(TAG, "pause started at unlock")
            }
        }
    }

    fun end(reason: EndReason, endedAt: Long = System.currentTimeMillis()) {
        val session = store.read() ?: return
        finish(session, reason, endedAt, now())
    }

    private fun finish(session: Session, reason: EndReason, endedAt: Long, now: Clock, notify: Boolean = true) {
        val planned = session.endsAt(now)
        val kept = session.keptMs(endedAt, planned)
        Log.i(TAG, "ended: $reason, kept ${kept / 1000}s")
        store.end(reason, endedAt, notify = notify, plannedEnd = planned, keptMs = kept)
    }

    fun lockNow(present: Boolean = false): Boolean = try {
        val elapsed = SystemClock.elapsedRealtime()
        if (elapsed - lastLock >= LOCK_DEBOUNCE_MS) {
            lastLock = elapsed
            policy.lockNow()
        } else {
            retryPresent = retryPresent || present
            handler.removeCallbacks(retry)
            handler.postDelayed(retry, lastLock + LOCK_DEBOUNCE_MS - elapsed)
        }
        true
    } catch (e: SecurityException) {
        Log.e(TAG, "device admin missing, ending the session", e)
        end(EndReason.Admin)
        false
    }

    val canShowLock: Boolean get() = Settings.canDrawOverlays(context)

    fun showLock(onScreen: Boolean = false) {
        if (!fullScreenTimer && !onScreen && !lockScreenVisible) return
        val shows = if (onScreen) {
            route().showsLock
        } else {
            settle()?.state.let { it is LockState.Locked || it is LockState.EndingEarly }
        }
        if (shows) launch(LockActivity::class.java, "lock screen")
    }

    fun syncService(): Boolean {
        if (store.read() == null) return true
        val running = SessionService.running ?: return startService()
        running.update()
        return true
    }

    fun onWake() {
        val had = store.read() != null
        checkpoint()
        enforce()
        if (had && store.read() == null && SessionService.running == null) onLockEnded()
        if (syncService()) return
        val resolved = settle() ?: return
        SessionNotification.post(context, resolved.state)
        scheduleWake(resolved.nextChangeMs)
    }

    val canScheduleExactAlarms: Boolean get() = alarms.canScheduleExactAlarms()

    fun scheduleWake(inMs: Long) {
        val at = SystemClock.elapsedRealtime() + minOf(inMs, WATCHDOG_MS)
        if (canScheduleExactAlarms) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, wake)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, wake)
        }
    }

    fun cancelWake() = alarms.cancel(wake)

    private fun startService(): Boolean = try {
        context.startForegroundService(Intent(context, SessionService::class.java))
        true
    } catch (e: IllegalStateException) {
        Log.w(TAG, "service start refused here, left to START_STICKY and the next wake", e)
        false
    }

    private fun settle(): Resolved? {
        val stored = store.read() ?: return null
        val now = now()
        val missing = when {
            !isAdminActive -> EndReason.Admin
            !isLockScreenSecure -> EndReason.ScreenLock
            !notificationsEnabled || notificationsHidden -> EndReason.Notifications
            isBackgroundRestricted -> EndReason.Restricted
            else -> null
        }
        if (missing != null) {
            finish(stored, missing, now.wall, now)
            return null
        }
        if (CrashGuard.tripped(store.crashes(now.bootCount), now.elapsed)) {
            store.clearCrashes()
            finish(stored, EndReason.Fault, now.wall, now)
            return null
        }
        val rules = Presets.find(stored.presetId)?.rules
        if (rules == null) {
            finish(stored, EndReason.Fault, now.wall, now)
            return null
        }
        val resolved = stored.resolve(now, rules)
        if (resolved == null) {
            val over = stored.over(now) ?: Over(EndReason.Time, stored.endsAt(now), stored.endsAt(now), stored.durationMs)
            Log.i(TAG, "ended: ${over.reason}, kept ${over.keptMs / 1000}s")
            store.end(over.reason, over.endedAt, plannedEnd = over.plannedEnd, keptMs = over.keptMs)
        }
        return resolved
    }

    private companion object {
        const val TAG = "SessionEngine"
        const val LOCK_DEBOUNCE_MS = 1_000L
        const val ARM_MARGIN_MS = 2_000L
        const val WATCHDOG_MS = 10 * 60_000L
        const val LOCK_SCREEN_SHOW_NOTIFICATIONS = "lock_screen_show_notifications"
        const val LOCK_SCREEN_SHOW_SILENT = "lock_screen_show_silent_notifications"
        const val MAX_EXITS = 8
    }
}
