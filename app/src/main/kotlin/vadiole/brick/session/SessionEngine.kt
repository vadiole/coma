package vadiole.brick.session

import android.app.KeyguardManager
import android.app.NotificationManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.provider.Settings
import android.util.Log

class SessionEngine(private val context: Context, val store: SessionStore) {
    private val policy = context.getSystemService(DevicePolicyManager::class.java)
    private val keyguard = context.getSystemService(KeyguardManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)
    val admin = ComponentName(context, AdminReceiver::class.java)
    private var lastLock = Long.MIN_VALUE / 2

    val isAdminActive: Boolean get() = policy.isAdminActive(admin)
    val isLockScreenSecure: Boolean get() = keyguard.isDeviceSecure
    val isKeyguardLocked: Boolean get() = keyguard.isKeyguardLocked
    val notificationsEnabled: Boolean
        get() = notifications.areNotificationsEnabled() &&
            notifications.getNotificationChannel(SessionService.CHANNEL_ID)?.importance != NotificationManager.IMPORTANCE_NONE
    val canStart: Boolean get() = isAdminActive && isLockScreenSecure && notificationsEnabled

    fun now() = Clock(
        wall = System.currentTimeMillis(),
        elapsed = SystemClock.elapsedRealtime(),
        bootCount = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1),
    )

    fun state(): LockState = settle()?.state ?: store.finished() ?: LockState.Idle

    fun resolved(): Resolved? = settle()

    fun start(durationMs: Long, preset: Preset): Boolean {
        if (!canStart || settle() != null) return false
        val session = Session.start(now(), durationMs, preset.id) ?: return false
        store.write(session, notify = true)
        Log.i(TAG, "started ${preset.id} for ${durationMs / 1000}s")
        return true
    }

    fun reserve(): Boolean {
        val reserved = settle()?.reserve() ?: return false
        store.write(reserved, notify = true)
        Log.i(TAG, "pause reserved")
        if (!isKeyguardLocked) enforce()
        return true
    }

    fun lockAgain() {
        val next = settle()?.lockAgain() ?: return
        store.write(next, notify = true)
        Log.i(TAG, "locked again early")
        enforce()
    }

    fun checkpoint() {
        val resolved = settle() ?: return
        store.write(resolved.session, notify = false)
    }

    fun enforce() {
        val resolved = settle() ?: return
        if (isKeyguardLocked) return
        when (resolved.state) {
            is LockState.Reserved -> {
                val paused = resolved.begin() ?: return
                store.write(paused, notify = true)
                Log.i(TAG, "pause started at unlock")
            }
            is LockState.Locked -> {
                Log.i(TAG, "unlocked outside a pause, locking")
                lockNow()
            }
            is LockState.Paused -> Unit
        }
    }

    fun end(reason: EndReason, endedAt: Long = System.currentTimeMillis()) {
        if (store.read() == null) return
        Log.i(TAG, "ended: $reason")
        store.end(reason, endedAt)
    }

    fun lockNow(): Boolean = try {
        val elapsed = SystemClock.elapsedRealtime()
        if (elapsed - lastLock >= LOCK_DEBOUNCE_MS) {
            lastLock = elapsed
            policy.lockNow()
        }
        true
    } catch (e: SecurityException) {
        Log.e(TAG, "device admin missing, ending the session", e)
        end(EndReason.Admin)
        false
    }

    fun syncService() {
        if (store.read() == null) return
        val running = SessionService.running
        if (running != null) running.update() else startService()
    }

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
            !notificationsEnabled -> EndReason.Notifications
            else -> null
        }
        if (missing != null) {
            end(missing, now.wall)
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
    }
}
