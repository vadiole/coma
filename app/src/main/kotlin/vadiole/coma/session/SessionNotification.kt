package vadiole.coma.session

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.drawable.Icon
import android.os.Build
import android.os.SystemClock
import android.util.Log
import android.widget.RemoteViews
import vadiole.coma.ComaApp
import vadiole.coma.R
import vadiole.coma.ui.LockActivity
import vadiole.coma.ui.MainActivity
import vadiole.coma.ui.common.Copy
import vadiole.coma.ui.common.formatEnd
import vadiole.coma.ui.common.say
import vadiole.coma.ui.common.sayDuration
import java.time.Instant

object SessionNotification {
    const val CHANNEL_ID = "lock"
    const val ID = 1
    const val EXTRA_PAUSE = "vadiole.coma.extra.PAUSE"
    const val EXTRA_GUIDE = "vadiole.coma.extra.GUIDE"
    private const val NOTICE_ID = 2
    private const val TAG = "SessionNotification"
    private const val ACCENT = 0xFF2C7D58.toInt()
    private const val NOTICE_MS = 60 * 60_000L
    private const val SILENT_GROUP = "silent"
    private var posted: List<Any?>? = null
    private var keyguardWatch: BroadcastReceiver? = null
    private var endedOverLock = false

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
        unwatchKeyguard(context)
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
        notification.contentIntent,
    )

    private fun promotes(notification: Notification): Boolean =
        promotable() && notification.isRequestPromotedOngoing

    private fun promotable(): Boolean = Build.VERSION.SDK_INT >= 36 && Build.VERSION.SDK_INT_FULL >= Build.VERSION_CODES_FULL.BAKLAVA_1

    private fun canPromote(context: Context): Boolean {
        if (!promotable()) return false
        if (!context.getSystemService(NotificationManager::class.java).canPostPromotedNotifications()) return false
        val session = ComaApp.engine.store.read() ?: return true
        return ComaApp.engine.store.demotedLock != session.startEndWall
    }

    fun onDismissed() {
        val store = ComaApp.engine.store
        store.read()?.let { store.demotedLock = it.startEndWall }
    }

    private fun card(context: Context, state: LockState.Active): Card {
        val until = context.getString(R.string.until, formatEnd(context, state.endAt))
        return when (state) {
            is LockState.Locked -> Card(context.getString(R.string.locked), until, state.endAt, pauseAction(context, state.pause))
            is LockState.Reserved -> Card(
                context.getString(R.string.pause_ready),
                until,
                state.endAt,
                unlock(context),
            )
            is LockState.Paused -> {
                val line = if (state.endsLock) {
                    context.getString(R.string.lock_ends_at, formatEnd(context, state.endAt))
                } else {
                    context.getString(R.string.locks_again_at, formatEnd(context, state.pauseEndAt))
                }
                if (ComaApp.engine.isKeyguardLocked) {
                    Card(context.getString(R.string.pause_ready), line, state.endAt, unlock(context))
                } else {
                    Card(
                        context.getString(R.string.paused),
                        line,
                        if (state.endsLock) state.endAt else state.pauseEndAt,
                        action(context, R.string.lock_now, NotificationActions.ACTION_LOCK).build(),
                    )
                }
            }
            is LockState.EndingEarly -> Card(
                context.getString(R.string.ending_early),
                context.getString(R.string.ends_at, formatEnd(context, state.endsEarlyAt)),
                state.endsEarlyAt,
                action(context, R.string.keep_locked, NotificationActions.ACTION_LOCK).build(),
            )
        }
    }

    private fun unlock(context: Context): Notification.Action =
        action(context, R.string.unlock, NotificationActions.ACTION_UNLOCK).setAuthenticationRequired(true).build()

    private fun pauseAction(context: Context, pause: Pause): Notification.Action? = when (pause) {
        is Pause.Available -> if (ComaApp.engine.canShowLock) action(context, R.string.emergency_pause, NotificationActions.ACTION_PAUSE).build() else null
        is Pause.NotYet -> disabled(context, context.getString(R.string.next_pause_at, formatEnd(context, pause.at)))
        Pause.NoneLeft -> disabled(context, context.getString(R.string.no_pauses_left))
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

    private fun open(context: Context, overLock: Boolean): PendingIntent = if (overLock) {
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, LockActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    } else {
        PendingIntent.getActivity(
            context,
            5,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    fun build(context: Context, state: LockState.Active): Notification {
        val open = open(context, state !is LockState.Paused || ComaApp.engine.isKeyguardLocked)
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
            .setContentTitle(context.getString(R.string.ended_early_at, formatEnd(context, finished.endedAt)))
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
            builder.addAction(Notification.Action.Builder(icon(context), context.getString(R.string.keep_running), guide).build())
        }
        return builder.build()
    }

    fun guides(reason: EndReason): Boolean = reason == EndReason.Stopped || reason == EndReason.Restricted

    fun postEnded(context: Context, finished: LockState.Finished) {
        val overLock = ComaApp.engine.keyguardUp
        val open = open(context, overLock)
        val title = context.say(R.string.duration_locked, sayDuration(context, finished.keptMs))
        val text = context.getString(if (finished.kind == EndKind.Early) R.string.notification_ended_early_text else R.string.ended_at, formatEnd(context, finished.endedAt))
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
            endedOverLock = overLock
            watchKeyguard(context.applicationContext)
        } catch (e: RuntimeException) {
            Log.w(TAG, "ended notification refused", e)
        }
    }

    private fun watchKeyguard(context: Context) {
        if (keyguardWatch != null) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val finished = ComaApp.engine.store.finished()?.takeIf { it.needsDone }
                val shown = context.getSystemService(NotificationManager::class.java).activeNotifications.any { it.id == ID }
                when {
                    finished == null || !shown || SessionService.running != null -> unwatchKeyguard(context)
                    ComaApp.engine.keyguardUp != endedOverLock -> postEnded(context, finished)
                }
            }
        }
        keyguardWatch = receiver
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        context.registerReceiver(receiver, filter)
    }

    private fun unwatchKeyguard(context: Context) {
        val receiver = keyguardWatch ?: return
        keyguardWatch = null
        context.applicationContext.unregisterReceiver(receiver)
    }

    fun cancelEnded(context: Context) {
        if (SessionService.running != null) return
        cancel(context)
    }

    fun cancelNotice(context: Context) {
        context.getSystemService(NotificationManager::class.java).cancel(NOTICE_ID)
    }

    fun postNotice(context: Context) {
        val store = ComaApp.engine.store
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
