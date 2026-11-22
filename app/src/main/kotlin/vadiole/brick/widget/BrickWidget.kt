package vadiole.brick.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.UserManager
import android.widget.RemoteViews
import vadiole.brick.BrickApp
import vadiole.brick.R
import vadiole.brick.session.LockState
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
            if (state is LockState.Active) {
                val paused = state is LockState.Paused
                val at = if (state is LockState.Paused) state.pauseEndAt else state.endAt
                val time = formatTime(context, at)
                val label = when {
                    paused -> R.string.widget_paused_label
                    isLaterDay(at) -> R.string.widget_active_label_tomorrow
                    else -> R.string.widget_active_label
                }
                views.setTextViewText(R.id.widget_label, context.getString(label))
                views.setTextViewText(R.id.widget_value, time)
                val description = if (paused) R.string.widget_paused_description else R.string.widget_active_description
                views.setContentDescription(android.R.id.background, context.getString(description, formatEnd(context, at)))
            } else {
                views.setTextViewText(R.id.widget_label, context.getString(R.string.widget_idle_label))
                views.setTextViewText(R.id.widget_value, context.getString(R.string.widget_idle_value))
                views.setContentDescription(android.R.id.background, context.getString(R.string.widget_idle_description))
            }
            val open = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            views.setOnClickPendingIntent(android.R.id.background, open)
            return views
        }
    }
}
