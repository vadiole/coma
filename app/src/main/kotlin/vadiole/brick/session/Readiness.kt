package vadiole.brick.session

import android.annotation.SuppressLint
import android.app.Activity
import android.app.StatusBarManager
import android.app.admin.DevicePolicyManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import vadiole.brick.R

enum class Requirement(val blocking: Boolean) {
    ScreenLock(true),
    Admin(true),
    Notifications(true),
    LockScreenNotifications(true),
    Background(true),
    Overlay(false),
    Tile(false),
    Battery(false),
}

class Readiness(private val context: Context, private val engine: SessionEngine) {
    private val store get() = engine.store
    private val power = context.getSystemService(PowerManager::class.java)
    private val packageUri get() = Uri.fromParts("package", context.packageName, null)

    fun isMet(requirement: Requirement): Boolean = when (requirement) {
        Requirement.Admin -> engine.isAdminActive
        Requirement.ScreenLock -> engine.isLockScreenSecure
        Requirement.Notifications -> engine.notificationsEnabled
        Requirement.LockScreenNotifications -> !engine.notificationsHidden
        Requirement.Background -> !engine.isBackgroundRestricted
        Requirement.Overlay -> Settings.canDrawOverlays(context)
        Requirement.Tile -> store.tileAdded
        Requirement.Battery -> power.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun missing(): List<Requirement> = Requirement.entries.filter { !isMet(it) && !isSkipped(it) }

    fun isSkipped(requirement: Requirement): Boolean = !requirement.blocking && requirement.name in store.skipped

    fun skip(requirement: Requirement) {
        if (!requirement.blocking && !isSkipped(requirement)) store.skipped += requirement.name
    }

    fun settleOptional() {
        Requirement.entries.filter { !it.blocking && isMet(it) }.forEach(::skip)
    }

    fun isRevived(requirement: Requirement): Boolean = requirement.name in store.revived

    fun onInterrupted(interruption: Interruption) {
        if (!interruption.forceStopped) revive(Requirement.Battery)
    }

    private fun revive(requirement: Requirement) {
        if (!isSkipped(requirement) || isRevived(requirement) || isMet(requirement)) return
        store.revived += requirement.name
        store.skipped -= requirement.name
    }

    @SuppressLint("BatteryLife")
    fun fixIntents(requirement: Requirement): List<Intent> = when (requirement) {
        Requirement.Admin -> listOf(
            Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, engine.admin)
                .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, context.getString(R.string.setup_admin_explanation, context.getString(R.string.app_name))),
        )
        Requirement.ScreenLock -> listOf(Intent(DevicePolicyManager.ACTION_SET_NEW_PASSWORD), Intent(Settings.ACTION_SECURITY_SETTINGS))
        Requirement.Notifications -> listOfNotNull(
            if (engine.appNotificationsEnabled) channelSettings() else null,
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
        )
        Requirement.LockScreenNotifications -> listOfNotNull(
            if (engine.channelHidden) channelSettings() else null,
            Intent(ACTION_LOCK_SCREEN_SETTINGS),
            Intent(ACTION_NOTIFICATION_SETTINGS),
            Intent(Settings.ACTION_SETTINGS),
        )
        Requirement.Background -> listOf(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri))
        Requirement.Overlay -> listOf(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, packageUri), Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
        Requirement.Tile -> emptyList()
        Requirement.Battery -> listOf(
            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, packageUri),
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
        )
    }

    fun fix(activity: Activity, requirement: Requirement, requestCode: Int = -1): Boolean {
        for (intent in fixIntents(requirement)) {
            try {
                @Suppress("DEPRECATION")
                if (requestCode >= 0) activity.startActivityForResult(intent, requestCode) else activity.startActivity(intent)
                return true
            } catch (_: ActivityNotFoundException) {
            } catch (_: SecurityException) {
            }
        }
        return false
    }

    val canRequestTile: Boolean get() = Build.VERSION.SDK_INT >= 33

    fun requestTile(onResult: (Boolean) -> Unit) {
        if (Build.VERSION.SDK_INT < 33) return onResult(false)
        context.getSystemService(StatusBarManager::class.java).requestAddTileService(
            ComponentName(context, LockTile::class.java),
            context.getString(R.string.app_name),
            Icon.createWithResource(context, R.drawable.ic_notification),
            context.mainExecutor,
        ) { result ->
            val added = result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ||
                result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED
            if (added) store.tileAdded = true
            onResult(added)
        }
    }

    private fun channelSettings() = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .putExtra(Settings.EXTRA_CHANNEL_ID, SessionNotification.CHANNEL_ID)

    private companion object {
        const val ACTION_LOCK_SCREEN_SETTINGS = "android.settings.LOCK_SCREEN_SETTINGS"
        const val ACTION_NOTIFICATION_SETTINGS = "android.settings.NOTIFICATION_SETTINGS"
    }
}
