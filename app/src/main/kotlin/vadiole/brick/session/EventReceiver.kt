package vadiole.brick.session

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import vadiole.brick.BrickApp

class EventReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in ACTIONS) return
        Log.i(TAG, "event ${intent.action}")
        BrickApp.engine.onWake()
        if (intent.action == Intent.ACTION_LOCKED_BOOT_COMPLETED) BrickApp.engine.showLock()
    }

    companion object {
        const val ACTION_REPOST = "vadiole.brick.action.REPOST"
        const val ACTION_TICK = "vadiole.brick.action.TICK"
        private const val TAG = "EventReceiver"
        private val ACTIONS = setOf(
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
            NotificationManager.ACTION_APP_BLOCK_STATE_CHANGED,
            NotificationManager.ACTION_NOTIFICATION_CHANNEL_BLOCK_STATE_CHANGED,
            ACTION_REPOST,
            ACTION_TICK,
        )
    }
}
