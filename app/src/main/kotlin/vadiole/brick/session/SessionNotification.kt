package vadiole.brick.session

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import vadiole.brick.BrickApp
import vadiole.brick.Chip
import vadiole.brick.R
import vadiole.brick.Tuning
import vadiole.brick.ui.LockActivity
import vadiole.brick.ui.MainActivity
import vadiole.brick.ui.common.Copy
import vadiole.brick.ui.common.formatAt
import vadiole.brick.ui.common.formatDuration
import vadiole.brick.ui.common.formatEnd
import vadiole.brick.ui.common.formatTime
import java.time.Instant

object SessionNotification {
    const val CHANNEL_ID = "lock"
    const val ID = 1
    private const val NOTICE_ID = 2
    private const val TAG = "SessionNotification"
    private const val ACCENT = 0xFF2C7D58.toInt()
    private const val NOTICE_MS = 60 * 60_000L
    private const val SILENT_GROUP = "silent"
    private var posted: List<Any?>? = null

    fun post(context: Context, state: LockState.Active) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val notification = build(context, state)
        val key = key(notification)
        if (key == posted && manager.activeNotifications.any { it.id == ID }) return
        manager.notify(ID, notification)
        posted = key
    }

    fun markUnseen(context: Context, state: LockState.Active) {
        if (!promotable() || canPromote(context)) return
        val manager = context.getSystemService(NotificationManager::class.java)
        if (manager.activeNotifications.none { it.id == ID }) return
        val notification = build(context, state)
        manager.notify(ID, notification)
        posted = key(notification)
    }

    fun posted(notification: Notification) {
        posted = key(notification)
    }

    fun cancel(context: Context) {
        posted = null
        context.getSystemService(NotificationManager::class.java).cancel(ID)
    }

    private fun key(notification: Notification): List<Any?> = listOf(
        notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString(),
        notification.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString(),
        notification.extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString(),
        notification.extras.getString(Notification.EXTRA_TEMPLATE),
        notification.`when` / 1000,
        notification.flags and Notification.FLAG_ONGOING_EVENT,
        if (promotable()) notification.shortCriticalText else null,
        promotes(notification),
    )

    private fun promotes(notification: Notification): Boolean =
        promotable() && notification.isRequestPromotedOngoing

    private fun promotable(): Boolean = Build.VERSION.SDK_INT >= 36 && Build.VERSION.SDK_INT_FULL >= Build.VERSION_CODES_FULL.BAKLAVA_1

    private fun canPromote(context: Context): Boolean {
        if (!promotable()) return false
        if (!context.getSystemService(NotificationManager::class.java).canPostPromotedNotifications()) return false
        val session = BrickApp.engine.store.read() ?: return true
        return BrickApp.engine.store.demotedLock != session.startEndWall
    }

    fun onDismissed() {
        val store = BrickApp.engine.store
        store.read()?.let { store.demotedLock = it.startEndWall }
    }

    fun build(context: Context, state: LockState.Active): Notification {
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, LockActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val repost = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, EventReceiver::class.java).setAction(EventReceiver.ACTION_REPOST),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val locked = context.getString(R.string.notification_locked_title, formatEnd(context, state.endAt))
        val title: String
        val text: String
        val expanded: String
        val until: Long
        when (state) {
            is LockState.Paused -> {
                if (state.endsLock) {
                    title = context.getString(R.string.notification_paused_end_title, formatEnd(context, state.endAt))
                    text = context.getString(R.string.notification_paused_end_text)
                    expanded = text
                    until = state.endAt
                } else {
                    title = formatAt(context, state.pauseEndAt, R.string.notification_paused_title, R.string.notification_paused_title_tomorrow)
                    text = formatAt(context, state.endAt, R.string.lock_ends_at, R.string.lock_ends_at_tomorrow)
                    expanded = context.getString(R.string.notification_paused_expanded, text)
                    until = state.pauseEndAt
                }
            }
            is LockState.EndingEarly -> {
                title = context.getString(R.string.notification_ending_title)
                text = context.getString(R.string.notification_ending_text, formatEnd(context, state.endsEarlyAt))
                expanded = text
                until = state.endsEarlyAt
            }
            is LockState.Reserved -> {
                title = locked
                text = context.getString(R.string.notification_reserved, formatDuration(context, state.pauseMs))
                expanded = text
                until = state.endAt
            }
            is LockState.Locked -> {
                title = locked
                val texts = Copy.notificationTexts(context, state, BrickApp.engine.store.read())
                text = texts.first
                expanded = texts.second
                until = state.endAt
            }
        }
        val counting = state !is LockState.Paused
        val builder = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ACCENT)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setDeleteIntent(repost)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setGroup(SILENT_GROUP)
            .setGroupAlertBehavior(Notification.GROUP_ALERT_SUMMARY)
            .setShowWhen(true)
            .setWhen(until)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setCategory(Notification.CATEGORY_STATUS)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
        if (counting && Tuning.CHIP == Chip.Adaptive && Build.VERSION.SDK_INT >= 37) {
            builder.setStyle(
                Notification.MetricStyle().addMetric(
                    Notification.Metric(
                        Notification.Metric.TimeDifference.forTimer(Instant.ofEpochMilli(until), Notification.Metric.TimeDifference.FORMAT_ADAPTIVE),
                        context.getString(R.string.notification_metric_left),
                    ),
                ),
            )
        } else {
            builder.setStyle(Notification.BigTextStyle().bigText(expanded))
            if (counting && Tuning.CHIP == Chip.Relative && Build.VERSION.SDK_INT >= 37) builder.setUsesChronometer(false)
        }
        if (promotable() && canPromote(context)) builder.setRequestPromotedOngoing(true)
        if (counting && Tuning.CHIP == Chip.EndTime && promotable()) builder.setShortCriticalText(formatTime(context, state.endAt))
        return builder.build()
    }

    private fun notice(context: Context, finished: LockState.Finished): Notification? {
        if (!Tuning.END_NOTICE || finished.kind != EndKind.Interrupted || finished.reason == EndReason.Notifications) return null
        val left = finished.plannedEnd + NOTICE_MS - System.currentTimeMillis()
        if (left <= 0) return null
        val cause = Copy.endCause(context, finished.reason)
        val open = PendingIntent.getActivity(
            context,
            2,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ACCENT)
            .setContentTitle(context.getString(R.string.notification_ended_early, formatEnd(context, finished.endedAt)))
            .setContentText(cause)
            .setStyle(Notification.BigTextStyle().bigText(cause))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setOngoing(false)
            .setOnlyAlertOnce(true)
            .setGroup(SILENT_GROUP)
            .setGroupAlertBehavior(Notification.GROUP_ALERT_SUMMARY)
            .setShowWhen(false)
            .setTimeoutAfter(left)
            .setCategory(Notification.CATEGORY_STATUS)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .build()
    }

    fun postEnded(context: Context, finished: LockState.Finished) {
        val open = PendingIntent.getActivity(
            context,
            3,
            Intent(context, LockActivity::class.java)
                .putExtra(LockActivity.EXTRA_END, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val title = context.getString(R.string.notification_ended_title, formatDuration(context, finished.keptMs))
        val text = context.getString(if (finished.kind == EndKind.Early) R.string.notification_ended_early_text else R.string.notification_ended_text, formatEnd(context, finished.endedAt))
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ACCENT)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setOngoing(false)
            .setOnlyAlertOnce(true)
            .setGroup(SILENT_GROUP)
            .setGroupAlertBehavior(Notification.GROUP_ALERT_SUMMARY)
            .setShowWhen(false)
            .setCategory(Notification.CATEGORY_STATUS)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .build()
        try {
            context.getSystemService(NotificationManager::class.java).notify(ID, notification)
            posted = null
        } catch (e: RuntimeException) {
            Log.w(TAG, "ended notification refused", e)
        }
    }

    fun cancelEnded(context: Context) {
        if (SessionService.running != null) return
        cancel(context)
    }

    fun cancelNotice(context: Context) {
        context.getSystemService(NotificationManager::class.java).cancel(NOTICE_ID)
    }

    fun postNotice(context: Context) {
        val store = BrickApp.engine.store
        val finished = store.finished() ?: return
        if (store.noticePosted == finished.endedAt) return
        val notification = notice(context, finished) ?: return
        try {
            context.getSystemService(NotificationManager::class.java).notify(NOTICE_ID, notification)
            store.noticePosted = finished.endedAt
        } catch (e: RuntimeException) {
            Log.w(TAG, "ended notice refused", e)
        }
    }
}
