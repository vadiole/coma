package vadiole.coma.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.os.UserManager
import android.text.format.DateFormat
import android.util.Log
import android.util.SizeF
import android.widget.RemoteViews
import vadiole.coma.ComaApp
import vadiole.coma.session.EventReceiver
import vadiole.coma.session.LockPlan
import java.time.ZoneId
import java.util.concurrent.Executors

open class WidgetProvider : AppWidgetProvider() {
    enum class Kind { Lock, Presets, Total }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ComaApp.engine.checkpoint()
        ComaApp.engine.syncService()
        val pending = goAsync()
        ComaWidget.update(context, force = true, done = pending::finish)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
        val pending = goAsync()
        ComaWidget.update(context, force = true, done = pending::finish)
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        ids.forEach { ComaWidget.forget(context, it) }
        WidgetConfig.remove(context, ids)
    }
}

class ComaWidget : WidgetProvider() {
    companion object {
        private const val TAG = "ComaWidget"
        private const val REFRESH_WINDOW_MS = 600_000L
        private const val DAY_MS = 24 * 60 * 60_000L
        private val pushed = HashMap<Int, String>()
        private val worker = Executors.newSingleThreadExecutor { task ->
            Thread({
                Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
                task.run()
            }, "widgets")
        }
        private val PREVIEWS = mapOf(
            WidgetProvider.Kind.Lock to listOf(SizeF(70f, 70f), SizeF(150f, 70f), SizeF(150f, 150f), SizeF(300f, 70f)),
            WidgetProvider.Kind.Presets to listOf(SizeF(150f, 150f), SizeF(300f, 70f), SizeF(300f, 150f)),
            WidgetProvider.Kind.Total to listOf(SizeF(70f, 70f), SizeF(150f, 70f), SizeF(150f, 150f)),
        )

        private fun component(context: Context, kind: WidgetProvider.Kind) = ComponentName(
            context,
            when (kind) {
                WidgetProvider.Kind.Lock -> ComaWidget::class.java
                WidgetProvider.Kind.Presets -> PresetsWidget::class.java
                WidgetProvider.Kind.Total -> TotalWidget::class.java
            },
        )

        fun forget(context: Context, id: Int) {
            worker.execute {
                pushed.remove(id)
                ComaApp.engine.store.setWidgetKey(id, null)
            }
        }

        fun update(context: Context, force: Boolean = false, done: () -> Unit = {}) {
            if (!context.getSystemService(UserManager::class.java).isUserUnlocked) return done()
            val app = context.applicationContext
            val status = WidgetStatus.of()
            worker.execute {
                try {
                    push(app, status, force)
                } finally {
                    done()
                }
            }
        }

        private fun push(context: Context, status: WidgetStatus?, force: Boolean) {
            try {
                val manager = AppWidgetManager.getInstance(context) ?: return
                val store = ComaApp.engine.store
                val views = WidgetViews(context)
                val shared = "$status|${store.lastDurationMs}|${store.lastPlan?.encode()}|${store.totalMs}|${config(context)}"
                val durations = HashSet<Long>()
                for (kind in WidgetProvider.Kind.entries) {
                    for (id in manager.getAppWidgetIds(component(context, kind))) {
                        if (status == null) durations += idleDurations(context, views, kind, id)
                        val options = manager.getAppWidgetOptions(id)
                        val sizes = sizes(options)
                        views.keyguard = options.getInt(AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY) == AppWidgetProviderInfo.WIDGET_CATEGORY_KEYGUARD
                        val key = "$kind|$shared|$sizes|${views.keyguard}|${WidgetConfig.key(context, id)}"
                        val previous = pushed[id] ?: store.widgetKey(id)
                        if (!force && previous == key) continue
                        manager.updateAppWidget(id, build(views, kind, id, sizes, status))
                        pushed[id] = key
                        if (previous != key) store.setWidgetKey(id, key)
                    }
                }
                schedule(context, nextRefresh(durations))
            } catch (e: RuntimeException) {
                Log.w(TAG, "widget update failed", e)
            }
        }

        fun push(context: Context, id: Int) {
            forget(context, id)
            update(context)
        }

        private fun idleDurations(context: Context, views: WidgetViews, kind: WidgetProvider.Kind, id: Int): List<Long> = when (kind) {
            WidgetProvider.Kind.Lock -> listOfNotNull((WidgetConfig.lock(context, id) ?: views.samePlan()).let { (it as? LockPlan.For)?.durationMs })
            WidgetProvider.Kind.Presets -> WidgetConfig.presets(context, id).mapNotNull { (it as? LockPlan.For)?.durationMs }
            WidgetProvider.Kind.Total -> emptyList()
        }

        private fun nextRefresh(durations: Set<Long>): Long {
            if (durations.isEmpty()) return 0L
            val now = System.currentTimeMillis()
            val zone = ZoneId.systemDefault()
            return durations.minOf { IdleClock.nextRefresh(now, it, zone) }
        }

        private fun build(views: WidgetViews, kind: WidgetProvider.Kind, id: Int, sizes: List<SizeF>, status: WidgetStatus?): RemoteViews {
            val context = views.context
            val each: (SizeF) -> RemoteViews = when (kind) {
                WidgetProvider.Kind.Lock -> { size -> views.lock(size, WidgetConfig.lock(context, id), status) }
                WidgetProvider.Kind.Presets -> { size -> views.presets(size, WidgetConfig.presets(context, id), status) }
                WidgetProvider.Kind.Total -> { size -> views.total(size) }
            }
            if (sizes.size == 1) return each(sizes[0])
            return RemoteViews(sizes.associateWith(each))
        }

        fun refreshPreview(context: Context) {
            if (!context.getSystemService(UserManager::class.java).isUserUnlocked) return
            val app = context.applicationContext
            worker.execute { generatePreview(app) }
        }

        private fun generatePreview(context: Context) {
            if (Build.VERSION.SDK_INT < 35) return
            try {
                val store = ComaApp.engine.store
                val manager = AppWidgetManager.getInstance(context) ?: return
                val key = "4|${store.lastDurationMs}|${store.lastPlan?.encode()}|${store.totalMs / 60_000L}|${config(context)}"
                val stored = store.widgetPreview
                val refused = "$key|${System.currentTimeMillis() / DAY_MS}"
                if (stored == refused) return
                val present = manager.getWidgetPreview(component(context, WidgetProvider.Kind.Lock), Process.myUserHandle(), AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN) != null
                if (present && stored == key) return
                val views = WidgetViews(context)
                var done = true
                for ((kind, sizes) in PREVIEWS) {
                    val preview = when (kind) {
                        WidgetProvider.Kind.Lock -> RemoteViews(sizes.associateWith { views.lock(it, null, null) })
                        WidgetProvider.Kind.Presets -> RemoteViews(sizes.associateWith { views.presets(it, WidgetConfig.defaultPresets, null) })
                        WidgetProvider.Kind.Total -> RemoteViews(sizes.associateWith { views.total(it) })
                    }
                    val categories = AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN or AppWidgetProviderInfo.WIDGET_CATEGORY_KEYGUARD
                    done = manager.setWidgetPreview(component(context, kind), categories, preview) && done
                }
                store.widgetPreview = if (done) key else refused
            } catch (e: RuntimeException) {
                Log.w(TAG, "widget preview refused", e)
            }
        }

        private fun config(context: Context): String {
            val configuration = context.resources.configuration
            return "${configuration.locales[0]}|${DateFormat.is24HourFormat(context)}|${configuration.fontScale}|${java.util.TimeZone.getDefault().id}"
        }

        private fun schedule(context: Context, at: Long) {
            val alarms = context.getSystemService(AlarmManager::class.java)
            val intent = PendingIntent.getBroadcast(
                context,
                2,
                Intent(context, EventReceiver::class.java).setAction(EventReceiver.ACTION_WIDGET),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            when {
                at <= 0L -> alarms.cancel(intent)
                alarms.canScheduleExactAlarms() -> alarms.setExact(AlarmManager.RTC, at, intent)
                else -> alarms.setWindow(AlarmManager.RTC, at, REFRESH_WINDOW_MS, intent)
            }
        }

        @Suppress("DEPRECATION")
        private fun sizes(options: Bundle): List<SizeF> {
            val reported = options.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES)
            if (!reported.isNullOrEmpty()) return reported.distinct()
            val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
            val maxW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH)
            val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
            val maxH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
            if (minW == 0 || minH == 0) return listOf(SizeF(180f, 100f))
            return listOf(SizeF(minW.toFloat(), maxH.toFloat()), SizeF(maxW.toFloat(), minH.toFloat())).distinct()
        }
    }
}

class PresetsWidget : WidgetProvider()

class TotalWidget : WidgetProvider()
