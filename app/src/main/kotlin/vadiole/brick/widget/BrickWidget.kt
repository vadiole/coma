package vadiole.brick.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.text.LineBreaker
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.os.SystemClock
import android.os.UserManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.format.DateFormat
import android.util.Log
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import vadiole.brick.BrickApp
import vadiole.brick.R
import vadiole.brick.Tuning
import vadiole.brick.WidgetColour
import vadiole.brick.session.EventReceiver
import vadiole.brick.ui.LockActivity
import vadiole.brick.ui.MainActivity

class BrickWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        BrickApp.engine.checkpoint()
        BrickApp.engine.syncService()
        update(context, force = true)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
        update(context, force = true)
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        ids.forEach {
            pushed.remove(it)
            BrickApp.engine.store.setWidgetKey(it, null)
        }
    }

    private enum class Size { Compact, Row, Tall }

    companion object {
        private const val TAG = "BrickWidget"
        private const val COMPACT_MAX_W = 120f
        private const val TALL_MIN_H = 170f
        private const val WIDE_MIN_W = 250f
        private const val TRAIL_SHARE = 0.45f
        private const val HERO_SHARE = 0.55f
        private const val HERO_FLOOR = 16f
        private const val CAPTION_SP = 13f
        private const val LABEL_SP = 17f
        private const val FONT_SCALE_CAP = 1.3f
        private const val LETTER_SPACING = -0.02f
        private const val GLYPH_H = 12.92f
        private const val REFRESH_WINDOW_MS = 600_000L
        private const val NARROW_ROW_W = 150f
        private val PREVIEW_SIZES = listOf(SizeF(100f, 80f), SizeF(170f, 80f), SizeF(250f, 80f), SizeF(170f, 180f), SizeF(250f, 250f))
        private const val COMPACT_CAPTION_LINES = 3
        private val pushed = HashMap<Int, String>()

        private fun component(context: Context) = ComponentName(context, BrickWidget::class.java)

        fun update(context: Context, force: Boolean = false) {
            if (!context.getSystemService(UserManager::class.java).isUserUnlocked) return
            try {
                val manager = AppWidgetManager.getInstance(context) ?: return
                val ids = manager.getAppWidgetIds(component(context))
                val face = WidgetFace.of(context)
                schedule(context, if (ids.isEmpty()) 0L else face.refreshAt)
                if (ids.isEmpty()) return
                val config = config(context)
                val store = BrickApp.engine.store
                for (id in ids) {
                    val sizes = sizes(manager.getAppWidgetOptions(id))
                    val key = "$face|$sizes|$config"
                    val previous = pushed[id] ?: store.widgetKey(id)
                    if (!force && previous == key) continue
                    manager.updateAppWidget(id, views(context, face, sizes))
                    pushed[id] = key
                    if (previous != key) store.setWidgetKey(id, key)
                }
            } catch (e: RuntimeException) {
                Log.w(TAG, "widget update failed", e)
            }
        }

        fun refreshPreview(context: Context) {
            if (Build.VERSION.SDK_INT < 35 || !context.getSystemService(UserManager::class.java).isUserUnlocked) return
            try {
                val store = BrickApp.engine.store
                val key = "$PREVIEW_SIZES|${store.lastDurationMs}|${store.lastPreset.id}|${config(context)}|${Tuning.IDLE_WIDGET}|${Tuning.WIDGET_COLOUR}"
                val manager = AppWidgetManager.getInstance(context) ?: return
                val component = component(context)
                val present = manager.getWidgetPreview(component, Process.myUserHandle(), AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN) != null
                if (present && store.widgetPreview == key) return
                val face = WidgetFace.idle(context, preview = true)
                val views = views(context, face, PREVIEW_SIZES)
                val categories = AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN or AppWidgetProviderInfo.WIDGET_CATEGORY_KEYGUARD
                if (manager.setWidgetPreview(component, categories, views)) store.widgetPreview = key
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
            if (minW == 0 || minH == 0) return listOf(SizeF(250f, 110f))
            return listOf(SizeF(minW.toFloat(), maxH.toFloat()), SizeF(maxW.toFloat(), minH.toFloat())).distinct()
        }

        private fun views(context: Context, face: WidgetFace, sizes: List<SizeF>): RemoteViews {
            if (sizes.size == 1) return build(context, face, sizes[0])
            return RemoteViews(sizes.associateWith { build(context, face, it) })
        }

        private fun classOf(size: SizeF): Size = when {
            size.width < COMPACT_MAX_W -> Size.Compact
            size.height >= TALL_MIN_H -> Size.Tall
            else -> Size.Row
        }

        private fun build(context: Context, face: WidgetFace, size: SizeF): RemoteViews {
            val type = classOf(size)
            val views = if (face.kind == WidgetFace.Kind.Centre) centre(context, face, type) else standard(context, face, size, type)
            val target = if (face.opensLock) LockActivity::class.java else MainActivity::class.java
            val open = PendingIntent.getActivity(
                context,
                if (face.opensLock) 1 else 0,
                Intent(context, target).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or if (face.opensLock) Intent.FLAG_ACTIVITY_NO_ANIMATION else 0),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            views.setOnClickPendingIntent(android.R.id.background, open)
            if (Tuning.WIDGET_COLOUR == WidgetColour.Paper) views.setInt(android.R.id.background, "setBackgroundResource", R.drawable.widget_background_paper)
            return views
        }

        private fun scale(context: Context) = minOf(context.resources.configuration.fontScale, FONT_SCALE_CAP)

        private fun centre(context: Context, face: WidgetFace, type: Size): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_centre)
            views.setViewVisibility(R.id.glyph, if (face.glyph && (type != Size.Row || face.rowGlyph)) View.VISIBLE else View.GONE)
            views.setTextViewText(R.id.label, face.hero)
            views.setTextViewTextSize(R.id.label, TypedValue.COMPLEX_UNIT_DIP, LABEL_SP * scale(context))
            text(views, R.id.label)
            return views
        }

        private fun text(views: RemoteViews, id: Int, secondary: Boolean = false) {
            if (Tuning.WIDGET_COLOUR != WidgetColour.Paper) return
            views.setColorStateList(id, "setTextColor", if (secondary) R.color.widget_secondary_paper else R.color.widget_text_paper)
        }

        private fun standard(context: Context, face: WidgetFace, size: SizeF, type: Size): RemoteViews {
            val layout = when (type) {
                Size.Compact -> R.layout.widget_compact
                Size.Row -> R.layout.widget_row
                Size.Tall -> R.layout.widget_tall
            }
            val views = RemoteViews(context.packageName, layout)
            val density = context.resources.displayMetrics.density
            val scale = scale(context)
            val captionDp = CAPTION_SP * scale
            val pad = when {
                type == Size.Compact -> 8f
                type == Size.Row && size.width < NARROW_ROW_W -> 12f
                else -> 16f
            }
            val innerW = size.width - 2 * pad
            val innerH = size.height - 2 * pad
            val captionPaint = paint(captionDp * density, hero = false)
            val caption = if (type == Size.Compact) face.compactCaption else face.caption
            val showLine = face.hasLine && (type == Size.Tall || type == Size.Row && size.width >= WIDE_MIN_W)
            val showPeriod = face.period != null && type != Size.Compact
            val lineText = face.line?.let { if (face.lineTarget > 0L) it.replace("%1\$s", "8:88:88") else it }

            val blockW = if (showLine && type == Size.Row && lineText != null) {
                val trailW = minOf(captionPaint.measureText(lineText) / density + 1f, innerW * TRAIL_SHARE)
                maxOf(innerW * HERO_SHARE, innerW - trailW - 8f)
            } else {
                innerW
            }
            val captionH = when {
                face.captionGlyph -> GLYPH_H + 8f
                caption != null -> height(caption, captionPaint, blockW, density, if (type == Size.Compact) COMPACT_CAPTION_LINES else 2) + 4f
                else -> 0f
            }
            val lineH = if (showLine && type == Size.Tall && lineText != null) height(lineText, captionPaint, innerW, density) + 8f else 0f
            val glyphH = if (face.glyph && type == Size.Tall) GLYPH_H + 8f else 0f
            val periodW = if (showPeriod) captionPaint.measureText(face.period.orEmpty().ifEmpty { periodSample(context) }) / density + 4f else 0f

            val unit = paint(100f * density)
            val widthPerDp = unit.measureText(face.widest.ifEmpty { "88:88" }) / density / 100f
            val metrics = unit.fontMetrics
            val heightPerDp = (metrics.descent - metrics.ascent) / density / 100f
            val cap = when (type) {
                Size.Compact -> 24f
                Size.Row -> 40f
                Size.Tall -> if (size.width < WIDE_MIN_W) 56f else 72f
            } * scale
            val byWidth = (blockW - periodW) / widthPerDp
            val byHeight = (innerH - captionH - lineH - glyphH) / heightPerDp
            val heroDp = maxOf(HERO_FLOOR, minOf(cap, byWidth, byHeight))

            val sidePx = (pad * density).toInt()
            val edgePx = (16f * density).toInt()
            val bottomPx = if (type == Size.Tall && !showLine) ((16f - metrics.descent / density / 100f * heroDp).coerceAtLeast(0f) * density).toInt() else edgePx
            if (type != Size.Compact) views.setViewPadding(android.R.id.background, sidePx, edgePx, sidePx, bottomPx)
            views.setViewVisibility(R.id.glyph, if (face.glyph && type == Size.Tall) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.captionGlyph, if (face.captionGlyph) View.VISIBLE else View.GONE)
            if (caption != null && !face.captionGlyph) {
                views.setViewVisibility(R.id.caption, View.VISIBLE)
                views.setTextViewText(R.id.caption, caption)
                if (type == Size.Compact) views.setInt(R.id.caption, "setMaxLines", COMPACT_CAPTION_LINES)
                views.setTextViewTextSize(R.id.caption, TypedValue.COMPLEX_UNIT_DIP, captionDp)
                views.setContentDescription(R.id.caption, face.spokenCaption)
                text(views, R.id.caption, secondary = true)
            } else {
                views.setViewVisibility(R.id.caption, View.GONE)
            }

            val heroIds = listOf(R.id.heroText, R.id.heroClock, R.id.heroTimer)
            val hero = when (face.kind) {
                WidgetFace.Kind.Clock -> R.id.heroClock
                WidgetFace.Kind.Timer -> R.id.heroTimer
                else -> R.id.heroText
            }
            heroIds.forEach { views.setViewVisibility(it, if (it == hero) View.VISIBLE else View.GONE) }
            views.setTextViewTextSize(hero, TypedValue.COMPLEX_UNIT_DIP, heroDp)
            text(views, hero)
            val (h24, h12) = WidgetFace.clockPatterns(context)
            when (face.kind) {
                WidgetFace.Kind.Clock -> {
                    views.setCharSequence(hero, "setFormat24Hour", h24)
                    views.setCharSequence(hero, "setFormat12Hour", h12)
                    views.setString(hero, "setTimeZone", face.zone)
                }
                WidgetFace.Kind.Timer -> {
                    views.setChronometer(hero, base(face.heroTarget), null, true)
                    views.setChronometerCountDown(hero, true)
                }
                else -> views.setTextViewText(hero, face.hero)
            }

            if (type != Size.Compact) {
                val clockPeriod = showPeriod && face.kind == WidgetFace.Kind.Clock
                val staticPeriod = showPeriod && face.kind != WidgetFace.Kind.Clock
                views.setViewVisibility(R.id.period, if (clockPeriod) View.VISIBLE else View.GONE)
                views.setViewVisibility(R.id.periodText, if (staticPeriod) View.VISIBLE else View.GONE)
                if (clockPeriod) {
                    views.setCharSequence(R.id.period, "setFormat12Hour", "a")
                    views.setCharSequence(R.id.period, "setFormat24Hour", "a")
                    views.setString(R.id.period, "setTimeZone", face.zone)
                    views.setTextViewTextSize(R.id.period, TypedValue.COMPLEX_UNIT_DIP, captionDp)
                    text(views, R.id.period, secondary = true)
                }
                if (staticPeriod) {
                    views.setTextViewText(R.id.periodText, face.period)
                    views.setTextViewTextSize(R.id.periodText, TypedValue.COMPLEX_UNIT_DIP, captionDp)
                    text(views, R.id.periodText, secondary = true)
                }

                val timed = face.lineTarget > 0L
                views.setViewVisibility(R.id.line, if (showLine && !timed) View.VISIBLE else View.GONE)
                views.setViewVisibility(R.id.lineTimer, if (showLine && timed) View.VISIBLE else View.GONE)
                if (showLine) {
                    val lineId = if (timed) R.id.lineTimer else R.id.line
                    if (timed) {
                        views.setChronometer(lineId, base(face.lineTarget), face.line, true)
                        views.setChronometerCountDown(lineId, true)
                    } else {
                        views.setTextViewText(lineId, face.line)
                    }
                    views.setTextViewTextSize(lineId, TypedValue.COMPLEX_UNIT_DIP, captionDp)
                    text(views, lineId, secondary = true)
                    if (type == Size.Row) {
                        views.setInt(lineId, "setMaxWidth", (innerW * TRAIL_SHARE * density).toInt())
                        val heroDescent = paint(heroDp * density).fontMetrics.descent
                        val lineDescent = captionPaint.fontMetrics.descent
                        views.setViewLayoutMargin(lineId, RemoteViews.MARGIN_BOTTOM, maxOf(0f, heroDescent - lineDescent), TypedValue.COMPLEX_UNIT_PX)
                    }
                }
            }
            return views
        }

        private fun base(target: Long): Long = SystemClock.elapsedRealtime() + (target - System.currentTimeMillis())

        private fun periodSample(context: Context): String = WidgetFace.timeParts(context, 0L).second ?: "PM"

        private fun paint(px: Float, hero: Boolean = true): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.SANS_SERIF
            textSize = px
            if (hero) letterSpacing = LETTER_SPACING
            fontFeatureSettings = "tnum"
        }

        private fun height(text: String, paint: TextPaint, widthDp: Float, density: Float, lines: Int = 2): Float {
            val width = (widthDp * density).toInt().coerceAtLeast(1)
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setIncludePad(false)
                .setMaxLines(lines)
                .setBreakStrategy(LineBreaker.BREAK_STRATEGY_BALANCED)
                .build()
            return layout.height / density
        }
    }
}
