package vadiole.brick.session

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import vadiole.brick.R
import vadiole.brick.ui.LockActivity
import vadiole.brick.ui.common.formatDuration
import vadiole.brick.ui.common.formatEnd
import vadiole.brick.ui.common.pauseLine

object SessionNotification {
    const val CHANNEL_ID = "session"
    const val ID = 1
    private const val ACCENT = 0xFF2C7D58.toInt()

    fun post(context: Context, state: LockState.Active) {
        context.getSystemService(NotificationManager::class.java).notify(ID, build(context, state))
    }

    fun cancel(context: Context) {
        context.getSystemService(NotificationManager::class.java).cancel(ID)
    }

    fun build(context: Context, state: LockState.Active): Notification {
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, LockActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val repost = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, EventReceiver::class.java).setAction(EventReceiver.ACTION_REPOST),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val end = formatEnd(context, state.endAt)
        val title: String
        val text: String
        val until: Long
        when (state) {
            is LockState.Paused -> {
                title = context.getString(R.string.notification_paused_title, formatEnd(context, state.pauseEndAt))
                text = context.getString(R.string.notification_paused_text)
                until = state.pauseEndAt
            }
            is LockState.Reserved -> {
                title = context.getString(R.string.notification_locked_title, end)
                text = context.getString(R.string.notification_reserved_text, formatDuration(context, state.pauseMs))
                until = state.endAt
            }
            is LockState.Locked -> {
                title = context.getString(R.string.notification_locked_title, end)
                text = when (val pause = state.pause) {
                    is Pause.Available -> context.getString(R.string.notification_available_text, formatDuration(context, pause.pauseMs))
                    else -> pauseLine(context, pause)
                }
                until = state.endAt
            }
        }
        return Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_lock_clock)
            .setColor(ACCENT)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setDeleteIntent(repost)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(true)
            .setWhen(until)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setCategory(Notification.CATEGORY_STATUS)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }
}
