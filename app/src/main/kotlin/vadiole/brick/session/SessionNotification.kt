package vadiole.brick.session

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.os.SystemClock
import android.util.Log
import android.widget.RemoteViews
import vadiole.brick.BrickApp
import vadiole.brick.R
import vadiole.brick.ui.LockActivity
import vadiole.brick.ui.MainActivity
import vadiole.brick.ui.common.Copy
import vadiole.brick.ui.common.formatDuration
import vadiole.brick.ui.common.formatEnd
import java.time.Instant

object SessionNotification {
    const val CHANNEL_ID = "lock"
    const val ID = 1
    const val EXTRA_PAUSE = "vadiole.brick.extra.PAUSE"
    const val EXTRA_GUIDE = "vadiole.brick.extra.GUIDE"
    private const val NOTICE_ID = 2
    private const val TAG = "SessionNotification"
    private const val ACCENT = 0xFF2C7D58.toInt()
    private const val NOTICE_MS = 60 * 60_000L
    private const val SILENT_GROUP = "silent"
    private var posted: List<Any?>? = null

    private class Card(val title: String, val line: String, val until: Long, val action: Notification.Action?)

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
        notification.extras.getString(Notification.EXTRA_TEMPLATE),
        notification.`when` / 1000,
        notification.flags and Notification.FLAG_ONGOING_EVENT,
        notification.actions?.map { "${it.title}|${it.actionIntent != null}" },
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

    private fun card(context: Context, state: LockState.Active): Card {
        val until = context.getString(R.string.notification_until, formatEnd(context, state.endAt))
        return when (state) {
            is LockState.Locked -> Card(context.getString(R.string.notification_locked), until, state.endAt, pauseAction(context, state.pause))
            is LockState.Reserved -> Card(
                context.getString(R.string.notification_ready),
                until,
                state.endAt,
                unlock(context),
            )
            is LockState.Paused -> {
                val line = if (state.endsLock) {
                    context.getString(R.string.lock_ends_at, formatEnd(context, state.endAt))
                } else {
                    context.getString(R.string.notification_locks_again, formatEnd(context, state.pauseEndAt))
                }
                if (BrickApp.engine.isKeyguardLocked) {
                    Card(context.getString(R.string.notification_ready), line, state.endAt, unlock(context))
                } else {
                    Card(
                        context.getString(R.string.notification_paused),
                        line,
                        if (state.endsLock) state.endAt else state.pauseEndAt,
                        action(context, R.string.notification_lock_now, NotificationActions.ACTION_LOCK).build(),
                    )
                }
            }
            is LockState.EndingEarly -> Card(
                context.getString(R.string.notification_ending_title),
                context.getString(R.string.notification_ending_text, formatEnd(context, state.endsEarlyAt)),
                state.endsEarlyAt,
                action(context, R.string.notification_keep_locked, NotificationActions.ACTION_LOCK).build(),
            )
        }
    }

    private fun unlock(context: Context): Notification.Action =
        action(context, R.string.notification_unlock, NotificationActions.ACTION_UNLOCK).setAuthenticationRequired(true).build()

    private fun pauseAction(context: Context, pause: Pause): Notification.Action? = when (pause) {
        is Pause.Available -> if (BrickApp.engine.canShowLock) action(context, R.string.notification_emergency_pause, NotificationActions.ACTION_PAUSE).build() else null
        is Pause.NotYet -> disabled(context, context.getString(R.string.notification_next_pause, formatEnd(context, pause.at)))
        Pause.NoneLeft -> disabled(context, context.getString(R.string.notification_no_pauses))
        Pause.NoPauses -> null
    }

    private fun action(context: Context, label: Int, name: String): Notification.Action.Builder {
        val intent = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, NotificationActions::class.java).setAction(name),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return Notification.Action.Builder(icon(context), context.getString(label), intent)
    }

    private fun disabled(context: Context, label: String): Notification.Action =
        Notification.Action.Builder(icon(context), label, null).build()

    private fun icon(context: Context): Icon = Icon.createWithResource(context, R.drawable.ic_notification)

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
        val card = card(context, state)
        val builder = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ACCENT)
            .setContentTitle(card.title)
            .setContentText(card.line)
            .setContentIntent(open)
            .setDeleteIntent(repost)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setGroup(SILENT_GROUP)
            .setGroupAlertBehavior(Notification.GROUP_ALERT_SUMMARY)
            .setCategory(Notification.CATEGORY_STATUS)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
        card.action?.let { builder.addAction(it) }
        val promote = canPromote(context)
        when {
            Build.VERSION.SDK_INT >= 37 -> builder
                .setShowWhen(false)
                .setUsesChronometer(false)
                .setStyle(
                    Notification.MetricStyle().addMetric(
                        Notification.Metric(
                            Notification.Metric.TimeDifference.forTimer(Instant.ofEpochMilli(card.until), Notification.Metric.TimeDifference.FORMAT_CHRONOMETER),
                            card.line,
                        ),
                    ),
                )
            promote -> builder
                .setShowWhen(true)
                .setWhen(card.until)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
            else -> builder
                .setShowWhen(false)
                .setStyle(Notification.DecoratedCustomViewStyle())
                .setCustomContentView(custom(context, R.layout.notification_small, card))
                .setCustomBigContentView(custom(context, R.layout.notification_big, card))
        }
        if (promotable() && promote) builder.setRequestPromotedOngoing(true)
        return builder.build()
    }

    private fun custom(context: Context, layout: Int, card: Card): RemoteViews {
        val views = RemoteViews(context.packageName, layout)
        views.setTextViewText(R.id.title, card.title)
        views.setTextViewText(R.id.line, card.line)
        views.setChronometer(R.id.timer, SystemClock.elapsedRealtime() + (card.until - System.currentTimeMillis()), null, true)
        views.setChronometerCountDown(R.id.timer, true)
        return views
    }

    private fun notice(context: Context, finished: LockState.Finished): Notification? {
        if (finished.kind != EndKind.Interrupted || finished.reason == EndReason.Notifications) return null
        val left = finished.plannedEnd + NOTICE_MS - System.currentTimeMillis()
        if (left <= 0) return null
        val cause = Copy.endCause(context, finished.reason)
        val open = PendingIntent.getActivity(
            context,
            2,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val builder = Notification.Builder(context, CHANNEL_ID)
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
        if (guides(finished.reason)) {
            val guide = PendingIntent.getActivity(
                context,
                4,
                Intent(context, MainActivity::class.java).putExtra(EXTRA_GUIDE, true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            builder.addAction(Notification.Action.Builder(icon(context), context.getString(R.string.notification_keep_running), guide).build())
        }
        return builder.build()
    }

    fun guides(reason: EndReason): Boolean = reason == EndReason.Stopped || reason == EndReason.Restricted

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
