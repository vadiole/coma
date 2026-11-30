package vadiole.coma.session

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import vadiole.coma.ComaApp
import vadiole.coma.widget.ComaWidget

class EventReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == ACTION_WIDGET) {
            val pending = goAsync()
            ComaWidget.update(context, force = true, done = pending::finish)
            return
        }
        if (action !in ACTIONS) return
        Log.i(TAG, "event $action")
        if (action == ACTION_REPOST) SessionNotification.onDismissed()
        ComaApp.engine.onWake()
        if (action == Intent.ACTION_LOCKED_BOOT_COMPLETED) ComaApp.engine.showLock()
        if (action in WIDGET_ACTIONS) {
            ComaWidget.refreshPreview(context)
            val pending = goAsync()
            ComaWidget.update(context, force = true, done = pending::finish)
        }
    }

    companion object {
        const val ACTION_REPOST = "vadiole.coma.action.REPOST"
        const val ACTION_TICK = "vadiole.coma.action.TICK"
        const val ACTION_WIDGET = "vadiole.coma.action.WIDGET"
        private const val TAG = "EventReceiver"
        private val WIDGET_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED,
        )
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
