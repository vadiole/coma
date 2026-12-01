package vadiole.coma.session

import android.annotation.SuppressLint
import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import vadiole.coma.R

enum class Requirement(val blocking: Boolean) {
    ScreenLock(true),
    Admin(true),
    Notifications(true),
    LockScreenNotifications(true),
    Background(true),
    Overlay(false),
    Battery(false),
}

class Readiness(private val context: Context, private val engine: SessionEngine) {
    private val power = context.getSystemService(PowerManager::class.java)
    private val packageUri get() = Uri.fromParts("package", context.packageName, null)

    fun isMet(requirement: Requirement): Boolean = when (requirement) {
        Requirement.Admin -> engine.isAdminActive
        Requirement.ScreenLock -> engine.isLockScreenSecure
        Requirement.Notifications -> engine.notificationsEnabled
        Requirement.LockScreenNotifications -> !engine.notificationsHidden
        Requirement.Background -> !engine.isBackgroundRestricted
        Requirement.Overlay -> Settings.canDrawOverlays(context)
        Requirement.Battery -> power.isIgnoringBatteryOptimizations(context.packageName)
    }

    // https://android.googlesource.com/platform/packages/modules/Permission/+/refs/tags/android-15.0.0_r1/service/java/com/android/ecm/EnhancedConfirmationService.java
    val overlayRestricted: Boolean
        get() {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return false
            val source = try {
                context.packageManager.getInstallSourceInfo(context.packageName).packageSource
            } catch (_: Exception) {
                return false
            }
            return source == PackageInstaller.PACKAGE_SOURCE_LOCAL_FILE || source == PackageInstaller.PACKAGE_SOURCE_DOWNLOADED_FILE
        }

    fun missing(): List<Requirement> = Requirement.entries.filter { it.blocking && !isMet(it) }

    @SuppressLint("BatteryLife")
    fun fixIntents(requirement: Requirement): List<Intent> = when (requirement) {
        Requirement.Admin -> listOf(
            Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, engine.admin)
                .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, context.getString(R.string.setup_admin_explanation)),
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

    private fun channelSettings() = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .putExtra(Settings.EXTRA_CHANNEL_ID, SessionNotification.CHANNEL_ID)

    private companion object {
        const val ACTION_LOCK_SCREEN_SETTINGS = "android.settings.LOCK_SCREEN_SETTINGS"
        const val ACTION_NOTIFICATION_SETTINGS = "android.settings.NOTIFICATION_SETTINGS"
    }
}
