package vadiole.brick.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.os.UserManager
import android.view.View
import android.widget.RemoteViews
import vadiole.brick.BrickApp
import vadiole.brick.R
import vadiole.brick.session.LockState
import vadiole.brick.ui.LockActivity
import vadiole.brick.ui.MainActivity
import vadiole.brick.ui.common.formatEnd
import vadiole.brick.ui.common.formatAt

class BrickWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        BrickApp.engine.checkpoint()
        BrickApp.engine.syncService()
        update(context)
    }

    companion object {
        fun update(context: Context) {
            if (!context.getSystemService(UserManager::class.java).isUserUnlocked) return
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, BrickWidget::class.java))
            if (ids.isEmpty()) return
            manager.updateAppWidget(ids, views(context))
        }

        private fun views(context: Context): RemoteViews {
            val state = BrickApp.engine.state()
            val views = RemoteViews(context.packageName, R.layout.widget)
            val active = state as? LockState.Active
            views.setViewVisibility(R.id.widget_idle, if (active == null) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.widget_active, if (active == null) View.GONE else View.VISIBLE)
            views.setInt(android.R.id.background, "setBackgroundResource", if (active == null) R.drawable.widget_background_idle else R.drawable.widget_background)
            if (active != null) {
                val paused = active as? LockState.Paused
                val at = paused?.pauseEndAt ?: active.endAt
                val caption = when {
                    paused == null -> context.getString(R.string.lock_until, formatEnd(context, active.endAt))
                    paused.endsLock -> formatAt(context, active.endAt, R.string.widget_paused_ends, R.string.widget_paused_ends_tomorrow)
                    else -> context.getString(R.string.widget_paused_locks, formatEnd(context, paused.pauseEndAt))
                }
                val leftMs = paused?.pauseLeftMs ?: active.leftMs
                views.setChronometer(R.id.widget_time, SystemClock.elapsedRealtime() + leftMs, null, true)
                views.setChronometerCountDown(R.id.widget_time, true)
                views.setTextViewText(R.id.widget_caption, caption)
                val description = if (paused != null) R.string.widget_paused_description else R.string.widget_active_description
                views.setContentDescription(android.R.id.background, context.getString(description, formatEnd(context, at)))
            } else {
                views.setContentDescription(android.R.id.background, context.getString(R.string.widget_idle_description, context.getString(R.string.app_name)))
            }
            val target = if (active == null) MainActivity::class.java else LockActivity::class.java
            val open = PendingIntent.getActivity(
                context,
                if (active == null) 0 else 1,
                Intent(context, target).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            views.setOnClickPendingIntent(android.R.id.background, open)
            return views
        }
    }
}
