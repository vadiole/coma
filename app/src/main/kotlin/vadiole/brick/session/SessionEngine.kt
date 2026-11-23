package vadiole.brick.session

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
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import vadiole.brick.ui.LockActivity
import java.time.DateTimeException

class SessionEngine(private val context: Context, val store: SessionStore) {
    private val policy = context.getSystemService(DevicePolicyManager::class.java)
    private val keyguard = context.getSystemService(KeyguardManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val activities = context.getSystemService(ActivityManager::class.java)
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

    val isAdminActive: Boolean get() = policy.isAdminActive(admin)
    val isLockScreenSecure: Boolean get() = keyguard.isDeviceSecure
    val isKeyguardLocked: Boolean get() = keyguard.isKeyguardLocked
    val isDeviceLocked: Boolean get() = keyguard.isDeviceLocked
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
        if (CrashGuard.tripped(store.crashes(now.bootCount), now.elapsed) && store.read() != null) {
            store.clearCrashes()
            store.end(EndReason.Fault, now.wall, notify = false, plannedEnd = store.read()?.endsAt(now) ?: now.wall)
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

    fun start(durationMs: Long, preset: Preset): Boolean {
        if (!canStart || settle() != null) return false
        val session = Session.start(now(), durationMs, preset.id) ?: return false
        store.clearCrashes()
        store.interruptions = emptyList()
        SessionNotification.cancelNotice(context)
        store.write(session, notify = true)
        Log.i(TAG, "started ${preset.id} for ${durationMs / 1000}s")
        return true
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

    fun interruptions(): List<Interruption> = store.interruptions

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
                readiness.onInterrupted(found)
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
        Log.i(TAG, "ended: $reason")
        store.end(reason, endedAt, plannedEnd = session.endsAt(now()))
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

    fun showLock() {
        if (!canShowLock || settle()?.state !is LockState.Locked) return
        try {
            context.startActivity(Intent(context, LockActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION))
        } catch (e: RuntimeException) {
            Log.w(TAG, "lock screen launch refused", e)
        }
    }

    fun syncService(): Boolean {
        if (store.read() == null) return true
        val running = SessionService.running ?: return startService()
        running.update()
        return true
    }

    fun onWake() {
        checkpoint()
        enforce()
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
            end(missing, now.wall)
            return null
        }
        if (CrashGuard.tripped(store.crashes(now.bootCount), now.elapsed)) {
            store.clearCrashes()
            end(EndReason.Fault, now.wall)
            return null
        }
        val rules = Presets.find(stored.presetId)?.rules
        if (rules == null) {
            end(EndReason.Fault, now.wall)
            return null
        }
        val resolved = stored.resolve(now, rules)
        if (resolved == null) end(EndReason.Time, stored.endsAt(now))
        return resolved
    }

    private companion object {
        const val TAG = "SessionEngine"
        const val LOCK_DEBOUNCE_MS = 1_000L
        const val WATCHDOG_MS = 10 * 60_000L
        const val LOCK_SCREEN_SHOW_NOTIFICATIONS = "lock_screen_show_notifications"
        const val LOCK_SCREEN_SHOW_SILENT = "lock_screen_show_silent_notifications"
        const val MAX_EXITS = 8
    }
}
