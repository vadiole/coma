package vadiole.brick.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.UserManager
import android.view.View
import android.widget.RemoteViews
import vadiole.brick.BrickApp
import vadiole.brick.R
import vadiole.brick.session.LockState
import vadiole.brick.ui.LockActivity
import vadiole.brick.ui.MainActivity
import vadiole.brick.ui.common.formatEnd
import vadiole.brick.ui.common.formatTime
import vadiole.brick.ui.common.isLaterDay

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
            if (active != null) {
                val paused = active is LockState.Paused
                val at = if (active is LockState.Paused) active.pauseEndAt else active.endAt
                val caption = when {
                    paused -> R.string.widget_paused_until
                    isLaterDay(at) -> R.string.widget_until_tomorrow
                    else -> R.string.widget_until
                }
                views.setTextViewText(R.id.widget_caption, context.getString(caption))
                views.setTextViewText(R.id.widget_time, formatTime(context, at))
                val description = if (paused) R.string.widget_paused_description else R.string.widget_active_description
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
