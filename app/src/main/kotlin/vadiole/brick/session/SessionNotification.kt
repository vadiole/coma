package vadiole.brick.session

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import vadiole.brick.BrickApp
import vadiole.brick.R
import vadiole.brick.ui.LockActivity
import vadiole.brick.ui.common.Copy
import vadiole.brick.ui.common.formatAt
import vadiole.brick.ui.common.formatDuration
import vadiole.brick.ui.common.formatEnd

object SessionNotification {
    const val CHANNEL_ID = "lock"
    const val ID = 1
    private const val ACCENT = 0xFF2C7D58.toInt()
    private var posted: List<Any>? = null

    fun post(context: Context, state: LockState.Active) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val notification = build(context, state)
        val key = key(notification)
        if (key == posted && manager.activeNotifications.any { it.id == ID }) return
        manager.notify(ID, notification)
        posted = key
    }

    fun posted(notification: Notification) {
        posted = key(notification)
    }

    fun cancel(context: Context) {
        posted = null
        context.getSystemService(NotificationManager::class.java).cancel(ID)
    }

    private fun key(notification: Notification): List<Any> = listOf(
        notification.extras.getCharSequence(Notification.EXTRA_TITLE).toString(),
        notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString(),
        notification.`when` / 1000,
    )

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
                title = context.getString(R.string.notification_paused_title)
                val at = if (state.endsLock) {
                    formatAt(context, state.endAt, R.string.lock_ends_at, R.string.lock_ends_at_tomorrow)
                } else {
                    formatAt(context, state.pauseEndAt, R.string.lock_locks_again, R.string.lock_locks_again_tomorrow)
                }
                text = context.getString(R.string.notification_paused_text, at)
                until = state.pauseEndAt
            }
            is LockState.Reserved -> {
                title = context.getString(R.string.notification_locked_title)
                text = context.getString(R.string.notification_until, end, context.getString(R.string.notification_reserved, formatDuration(context, state.pauseMs)))
                until = state.endAt
            }
            is LockState.Locked -> {
                title = context.getString(R.string.notification_locked_title)
                text = Copy.notificationText(context, state, BrickApp.engine.store.read())
                until = state.endAt
            }
        }
        return Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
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
            .apply { if (Build.VERSION.SDK_INT >= 36 && Build.VERSION.SDK_INT_FULL >= Build.VERSION_CODES_FULL.BAKLAVA_1) setRequestPromotedOngoing(true) }
            .build()
    }
}
