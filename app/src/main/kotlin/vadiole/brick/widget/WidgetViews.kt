package vadiole.brick.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.icu.text.NumberFormat
import android.net.Uri
import android.os.SystemClock
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.format.DateFormat
import android.text.style.RelativeSizeSpan
import android.util.SizeF
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.RemoteViews
import vadiole.brick.BrickApp
import vadiole.brick.R
import vadiole.brick.session.LockPlan
import vadiole.brick.session.NotificationActions
import vadiole.brick.session.SessionNotification
import vadiole.brick.ui.LockActivity
import vadiole.brick.ui.MainActivity
import vadiole.brick.ui.common.Copy
import vadiole.brick.ui.common.formatDuration
import vadiole.brick.ui.common.formatTime
import vadiole.brick.ui.common.spokenDuration
import vadiole.brick.ui.kit.Type
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

internal class WidgetViews(val context: Context) {
    private val scale = minOf(context.resources.configuration.fontScale, FONT_SCALE_CAP)
    private val rtl = context.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
    private val store = BrickApp.engine.store
    private val locale: Locale = context.resources.configuration.locales[0] ?: Locale.getDefault()

    enum class Form { Small, Pill, Big, Row, Tall }

    fun lockForm(size: SizeF): Form = when {
        size.width < ONE_MAX_W -> Form.Small
        size.width < TWO_MAX_W -> if (size.height < TALL_MIN_H) Form.Pill else Form.Big
        else -> Form.Row
    }

    fun presetsForm(size: SizeF): Form = when {
        size.width < TWO_MAX_W -> Form.Big
        size.height < TALL_MIN_H -> Form.Row
        else -> Form.Tall
    }

    fun totalForm(size: SizeF): Form = when {
        size.width < ONE_MAX_W -> Form.Small
        size.height < TALL_MIN_H -> Form.Pill
        else -> Form.Big
    }

    fun samePlan(): LockPlan.For = LockPlan.For(store.lastDurationMs.coerceIn(MIN_MS, MAX_MS))

    fun lock(size: SizeF, configured: LockPlan?, status: WidgetStatus?): RemoteViews = host(lockContent(size, configured, status))

    fun presets(size: SizeF, plans: List<LockPlan>, status: WidgetStatus?): RemoteViews = host(presetsContent(size, plans, status))

    fun total(size: SizeF): RemoteViews = host(totalContent(size))

    private fun host(content: RemoteViews): RemoteViews = RemoteViews(context.packageName, R.layout.widget_host).apply {
        removeAllViews(R.id.host)
        addView(R.id.host, content)
    }

    private fun lockContent(size: SizeF, configured: LockPlan?, status: WidgetStatus?): RemoteViews {
        val plan = configured ?: samePlan()
        val form = lockForm(size)
        if (status != null) {
            return when {
                form == Form.Small -> statusShape(size, status, big = false)
                form == Form.Pill -> statusPill(size, status)
                form == Form.Big && plan is LockPlan.Until -> statusColumn(size, status, wide = false)
                form == Form.Big -> statusShape(size, status, big = true)
                else -> statusRow(size, status, tall = false)
            }
        }
        val views = when (form) {
            Form.Small -> lockShape(size, plan, big = false)
            Form.Pill -> lockPill(size, plan)
            Form.Big -> if (plan is LockPlan.Until) lockNight(size, plan) else lockShape(size, plan, big = true)
            else -> lockRow(size, plan)
        }
        views.setOnClickPendingIntent(android.R.id.background, start(plan))
        views.setContentDescription(android.R.id.background, spoken(plan))
        return views
    }

    private fun lockShape(size: SizeF, plan: LockPlan, big: Boolean): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_shape)
        views.setImageViewResource(R.id.shape, R.drawable.widget_cookie9_primary)
        val inner = minOf(size.width, size.height) * SHAPE_INNER
        when (plan) {
            is LockPlan.For -> {
                val text = units(lines(formatDuration(context, plan.durationMs)), if (big) 0.55f else 0.62f)
                views.text(if (big) R.id.value else R.id.valueStrong, text, fit(text, if (big) 38f else 20f, inner, if (big) 400 else 500), R.color.w_on_primary)
                if (big) views.clock(R.id.subClock, R.string.until, plan.durationMs, R.color.w_on_primary)
            }
            is LockPlan.Until -> {
                views.text(R.id.label, context.getString(R.string.widget_until_label), sp(12f), R.color.w_on_primary)
                views.setInt(R.id.label, "setMaxWidth", px(60f))
                val text = units(wake(plan), 0.62f)
                views.text(R.id.valueStrong, text, fit(text, 20f, inner, 500), R.color.w_on_primary)
            }
        }
        if (big) views.setTextViewTextSize(R.id.subClock, TypedValue.COMPLEX_UNIT_DIP, sp(13f))
        return views
    }

    private fun lockPill(size: SizeF, plan: LockPlan): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_pill)
        val inner = size.width - PILL_SIDES
        when (plan) {
            is LockPlan.For -> {
                val text = units(formatDuration(context, plan.durationMs), 0.58f)
                views.text(R.id.value, text, fit(text, 26f, inner), R.color.w_on_primary)
                views.clock(R.id.subClock, R.string.until, plan.durationMs, R.color.w_on_primary)
            }
            is LockPlan.Until -> {
                val text = units(context.getString(R.string.until, wake(plan)), 0.58f)
                views.text(R.id.value, text, fit(text, 26f, inner), R.color.w_on_primary)
            }
        }
        return views
    }

    private fun lockNight(size: SizeF, plan: LockPlan.Until): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_column)
        views.setInt(android.R.id.background, "setBackgroundResource", R.drawable.widget_card_night)
        views.text(R.id.label, context.getString(R.string.widget_until_label), null, R.color.w_night_ink)
        val text = units(wake(plan), 0.4f)
        views.text(R.id.value, text, fit(text, 64f, size.width - 32f), R.color.w_night_hi)
        views.setViewVisibility(R.id.space, View.VISIBLE)
        button(views, R.id.cta, context.getString(R.string.widget_lock), Button.Block, R.drawable.widget_button_night, R.color.w_on_night_accent)
        return views
    }

    private fun lockRow(size: SizeF, plan: LockPlan): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_row)
        val label = context.getString(R.string.widget_lock)
        val inner = size.width - ROW_SIDES - buttonWidth(label, Button.Big) - 12f
        when (plan) {
            is LockPlan.For -> {
                val text = units(formatDuration(context, plan.durationMs), 0.5f)
                views.text(R.id.value, text, fit(text, 32f, inner), R.color.w_on_surface)
                views.clock(R.id.lineClock, R.string.until, plan.durationMs, null)
            }
            is LockPlan.Until -> {
                val text = units(context.getString(R.string.until, wake(plan)), 0.5f)
                views.text(R.id.value, text, fit(text, 32f, inner), R.color.w_on_surface)
            }
        }
        button(views, R.id.cta, label, Button.Big, R.drawable.widget_button_primary_big, R.color.w_on_primary)
        return views
    }

    private class Look(val short: String, val cap: String, val sub: String?, val action: String?, val until: Long, val time: Long)

    private fun look(status: WidgetStatus): Look = when (status) {
        is WidgetStatus.Locked -> Look(
            context.getString(R.string.locked),
            context.getString(R.string.locked_until, formatTime(context, status.endAt)),
            context.getString(R.string.until, formatTime(context, status.endAt)),
            null,
            status.endAt,
            0L,
        )
        is WidgetStatus.Paused -> {
            val label = context.getString(if (status.endsLock) R.string.widget_paused_end else R.string.widget_paused)
            Look(label, label, context.getString(R.string.widget_at, formatTime(context, status.until)), context.getString(R.string.lock_now), status.until, 0L)
        }
        is WidgetStatus.Ending -> {
            val label = context.getString(R.string.ending_early)
            Look(label, label, context.getString(R.string.widget_at, formatTime(context, status.until)), context.getString(R.string.keep_locked), status.until, 0L)
        }
        is WidgetStatus.Early -> Look(
            context.getString(R.string.ended_early),
            context.getString(R.string.widget_ended_early),
            context.getString(R.string.widget_at, formatTime(context, status.endedAt)),
            if (SessionNotification.guides(status.reason)) context.getString(R.string.keep_running) else null,
            0L,
            status.endedAt,
        )
    }

    private fun statusInk(status: WidgetStatus): Int = when (status) {
        is WidgetStatus.Locked -> R.color.w_on_primary
        is WidgetStatus.Early -> R.color.w_on_error_container
        else -> R.color.w_on_surface
    }

    private fun valueInk(status: WidgetStatus, onCard: Boolean): Int = when (status) {
        is WidgetStatus.Locked -> if (onCard) R.color.w_primary else R.color.w_on_primary
        is WidgetStatus.Paused -> R.color.w_primary
        is WidgetStatus.Ending -> R.color.w_on_surface
        is WidgetStatus.Early -> if (onCard) R.color.w_on_surface else R.color.w_on_error_container
    }

    private fun RemoteViews.value(look: Look, design: Float, avail: Float, ink: Int, strong: Boolean = false) {
        val weight = if (strong) 500 else 400
        if (look.until > 0L) {
            val id = if (strong) R.id.timerStrong else R.id.timer
            val left = look.until - System.currentTimeMillis()
            val sample = if (left >= 3_600_000L) "8:88:88" else "88:88"
            setViewVisibility(id, View.VISIBLE)
            setChronometer(id, SystemClock.elapsedRealtime() + left, null, true)
            setChronometerCountDown(id, true)
            setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_DIP, fit(sample, design, avail, weight))
            setColorStateList(id, "setTextColor", ink)
        } else {
            val text = units(formatTime(context, look.time), 0.5f)
            text(if (strong) R.id.valueStrong else R.id.value, text, fit(text, design, avail, weight), ink)
        }
    }

    private fun statusShape(size: SizeF, status: WidgetStatus, big: Boolean): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_shape)
        val look = look(status)
        val ink = statusInk(status)
        views.setImageViewResource(
            R.id.shape,
            when (status) {
                is WidgetStatus.Locked -> R.drawable.widget_cookie9_primary
                is WidgetStatus.Early -> R.drawable.widget_cookie9_error
                else -> R.drawable.widget_cookie9_surface
            },
        )
        val inner = minOf(size.width, size.height) * SHAPE_INNER
        val early = status is WidgetStatus.Early
        views.text(R.id.label, if (big && early) look.cap else look.short, sp(if (big) 13f else 12f), ink)
        views.setInt(R.id.label, "setMaxWidth", px(if (big) 112f else 60f))
        views.value(look, if (big) 34f else 17f, inner, valueInk(status, onCard = false), strong = !big)
        if (big && !early) {
            views.text(R.id.sub, look.sub, sp(13f), ink)
            look.action?.let { action(views, it, status) }
        }
        open(views, status)
        return views
    }

    private fun statusPill(size: SizeF, status: WidgetStatus): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_pill)
        val look = look(status)
        val ink = statusInk(status)
        views.setInt(
            android.R.id.background,
            "setBackgroundResource",
            when (status) {
                is WidgetStatus.Locked -> R.drawable.widget_pill_primary
                is WidgetStatus.Early -> R.drawable.widget_pill_error
                else -> R.drawable.widget_pill_surface
            },
        )
        views.text(R.id.label, look.short, sp(13f), ink)
        views.value(look, 28f, size.width - PILL_SIDES, valueInk(status, onCard = false))
        open(views, status)
        return views
    }

    private fun statusRow(size: SizeF, status: WidgetStatus, tall: Boolean): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_row)
        val look = look(status)
        val early = status is WidgetStatus.Early
        if (tall) views.setViewPadding(android.R.id.background, px(24f), px(20f), px(20f), px(20f))
        val kind = if (early) Button.Normal else Button.Big
        val buttonW = look.action?.let { buttonWidth(it, kind) + 12f } ?: 0f
        val inner = size.width - ROW_SIDES - buttonW
        if (early) {
            views.text(R.id.title, look.cap, null, R.color.w_early_title)
            views.text(R.id.label, look.sub, null, null)
        } else {
            views.text(R.id.label, look.cap, null, null)
            views.value(look, if (tall) 64f else 32f, inner, valueInk(status, onCard = true))
            if (tall) {
                views.text(R.id.cause, look.sub.takeIf { status !is WidgetStatus.Locked }, null, null)
            } else if (look.sub != null && status !is WidgetStatus.Locked) {
                views.text(R.id.sub, look.sub, null, null)
                views.setViewLayoutMargin(R.id.sub, RemoteViews.MARGIN_START, 4f, TypedValue.COMPLEX_UNIT_DIP)
            }
        }
        look.action?.let { action(views, it, status, kind) }
        open(views, status)
        return views
    }

    private fun statusColumn(size: SizeF, status: WidgetStatus, wide: Boolean): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_column)
        val look = look(status)
        val early = status is WidgetStatus.Early
        if (wide) views.setViewPadding(android.R.id.background, px(24f), px(20f), px(20f), px(20f))
        if (early) {
            views.text(R.id.title, look.cap, if (wide) sp(24f) else null, R.color.w_early_title)
            views.text(R.id.label, look.sub, null, null)
            if (wide) views.text(R.id.cause, Copy.endCause(context, status.reason), null, null)
        } else {
            views.text(R.id.label, look.cap, null, null)
            views.value(look, 52f, size.width - 32f, valueInk(status, onCard = true))
            views.text(R.id.sub, look.sub.takeIf { status !is WidgetStatus.Locked }, null, null)
        }
        if (look.action != null) {
            views.setViewVisibility(R.id.space, View.VISIBLE)
            action(views, look.action, status, if (wide) Button.Normal else Button.Block)
        } else {
            views.setViewVisibility(R.id.topSpace, View.VISIBLE)
        }
        open(views, status)
        return views
    }

    private fun presetsContent(size: SizeF, plans: List<LockPlan>, status: WidgetStatus?): RemoteViews {
        val form = presetsForm(size)
        if (status != null) {
            return when (form) {
                Form.Big -> statusColumn(size, status, wide = false)
                Form.Row -> statusRow(size, status, tall = false)
                else -> if (status is WidgetStatus.Early) statusColumn(size, status, wide = true) else statusRow(size, status, tall = true)
            }
        }
        val row = form == Form.Row
        val rich = form == Form.Tall
        val views = RemoteViews(context.packageName, if (row) R.layout.widget_presets_row else R.layout.widget_presets_grid)
        val last = store.lastPlan
        val positions = if (row) listOf("l", "m", "m", "r") else listOf("tl", "tr", "bl", "br")
        val tileW = if (row) size.width / 4f else size.width / 2f
        plans.forEachIndexed { index, plan ->
            val tile = TILES[index]
            val on = plan == last && plan is LockPlan.For
            val night = plan is LockPlan.Until
            val position = mirror(positions[index])
            views.setInt(
                tile.root,
                "setBackgroundResource",
                when {
                    on -> R.drawable.widget_tile_on
                    night -> tileDrawable("night", position)
                    else -> tileDrawable("surface", position)
                },
            )
            val valueInk = when {
                on -> R.color.w_on_primary
                night -> R.color.w_night_hi
                else -> R.color.w_primary
            }
            val ink = when {
                on -> R.color.w_on_primary
                night -> R.color.w_night_ink
                else -> R.color.w_on_surface
            }
            val avail = tileW - if (rich) 44f else 12f
            views.setViewVisibility(tile.value, View.GONE)
            views.setViewVisibility(tile.rich, View.GONE)
            if (rich) {
                views.setInt(tile.root, "setGravity", Gravity.BOTTOM or Gravity.START)
                views.setViewPadding(tile.root, px(if (on) 26f else 18f), px(12f), px(18f), px(14f))
                views.setInt(tile.value, "setGravity", Gravity.START)
            }
            when (plan) {
                is LockPlan.For -> {
                    val text = if (rich) units(formatDuration(context, plan.durationMs), 0.55f) else units(lines(formatDuration(context, plan.durationMs)), 0.7f)
                    val design = if (rich) 28f else if (row) 18f else 20f
                    views.text(if (rich) tile.rich else tile.value, text, fit(text, design, avail, if (rich) 400 else 500), valueInk)
                    views.setViewVisibility(tile.cap, View.GONE)
                    if (rich) views.clock(tile.sub, R.string.until, plan.durationMs, ink) else views.setViewVisibility(tile.sub, View.GONE)
                }
                is LockPlan.Until -> {
                    if (rich) {
                        val text = units(context.getString(R.string.until, wake(plan)), 0.5f)
                        views.text(tile.rich, text, fit(text, 28f, avail), valueInk)
                        views.setViewVisibility(tile.cap, View.GONE)
                    } else {
                        views.text(tile.cap, context.getString(R.string.widget_until_label), null, ink)
                        val text = units(wake(plan), 0.7f)
                        views.text(tile.value, text, fit(text, if (row) 18f else 20f, avail, 500), valueInk)
                    }
                    views.setViewVisibility(tile.sub, View.GONE)
                }
            }
            views.setOnClickPendingIntent(tile.root, start(plan))
            views.setContentDescription(tile.root, spoken(plan))
        }
        return views
    }

    private fun totalContent(size: SizeF): RemoteViews {
        val totalMs = store.totalMs
        val totalMinutes = totalMs / 60_000L
        val hours = totalMinutes / 60
        val minutes = (totalMinutes % 60).toInt()
        val grouped = NumberFormat.getIntegerInstance(locale).format(hours)
        val hoursText = context.getString(R.string.widget_hours, grouped)
        val minutesText = context.getString(R.string.duration_minutes, minutes)
        val label = context.getString(R.string.widget_total_label)
        val views = when (totalForm(size)) {
            Form.Small -> {
                val views = shape(R.drawable.widget_scallop12_surface)
                val text = units(if (hours > 0) hoursText else minutesText, 0.7f)
                views.text(R.id.valueStrong, text, fit(text, 18f, minOf(size.width, size.height) * SHAPE_INNER, 500), R.color.w_on_surface)
                views
            }
            Form.Pill -> {
                val views = RemoteViews(context.packageName, R.layout.widget_column)
                views.setViewPadding(android.R.id.background, px(20f), px(12f), px(20f), px(12f))
                views.setViewVisibility(R.id.topSpace, View.VISIBLE)
                views.setViewVisibility(R.id.space, View.VISIBLE)
                val text = units(if (hours > 0) context.getString(R.string.widget_total_hours_minutes, grouped, minutes) else minutesText, 0.65f)
                views.text(R.id.valueStrong, text, fit(text, 22f, size.width - 40f, 500), R.color.w_on_surface)
                views.text(R.id.label, null, null, null)
                views.text(R.id.cause, label, null, null)
                views.setViewLayoutMargin(R.id.cause, RemoteViews.MARGIN_TOP, 0f, TypedValue.COMPLEX_UNIT_DIP)
                views
            }
            else -> {
                val views = shape(R.drawable.widget_scallop12_surface)
                val inner = minOf(size.width, size.height) * SHAPE_INNER
                val text = units(if (hours > 0) hoursText else minutesText, 0.5f)
                views.text(R.id.valueStrong, text, fit(text, 44f, inner, 500), R.color.w_on_surface)
                if (hours > 0) {
                    val rest = units(minutesText, 0.7f)
                    views.text(R.id.value2, rest, fit(rest, 22f, inner), R.color.w_on_surface)
                }
                views.text(R.id.sub, label, sp(13f), R.color.w_on_surface)
                views
            }
        }
        views.setOnClickPendingIntent(android.R.id.background, activity(MainActivity::class.java, Intent(), 10))
        views.setContentDescription(android.R.id.background, context.getString(R.string.widget_total_spoken, spokenDuration(context, totalMinutes * 60_000L)))
        return views
    }

    private fun shape(drawable: Int): RemoteViews = RemoteViews(context.packageName, R.layout.widget_shape).apply {
        setImageViewResource(R.id.shape, drawable)
    }

    private fun open(views: RemoteViews, status: WidgetStatus) {
        val intent = if (status.opensLock) {
            activity(LockActivity::class.java, Intent().addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION), 11)
        } else {
            activity(MainActivity::class.java, Intent(), 12)
        }
        views.setOnClickPendingIntent(android.R.id.background, intent)
    }

    private enum class Button(val height: Float, val side: Float, val text: Float) { Small(32f, 14f, 13f), Block(40f, 10f, 13f), Normal(48f, 20f, 14f), Big(64f, 28f, 16f) }

    private fun button(views: RemoteViews, id: Int, label: String, kind: Button, background: Int, ink: Int) {
        views.setViewVisibility(id, View.VISIBLE)
        views.setTextViewText(id, label)
        views.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_DIP, sp(kind.text))
        views.setColorStateList(id, "setTextColor", ink)
        views.setInt(id, "setBackgroundResource", background)
        views.setViewPadding(id, px(kind.side), 0, px(kind.side), 0)
        views.setViewLayoutHeight(id, kind.height, TypedValue.COMPLEX_UNIT_DIP)
        if (kind == Button.Block) views.setViewLayoutWidth(id, ViewGroup.LayoutParams.MATCH_PARENT.toFloat(), TypedValue.COMPLEX_UNIT_PX)
    }

    private fun action(views: RemoteViews, label: String, status: WidgetStatus, kind: Button = Button.Small) {
        val early = status is WidgetStatus.Early
        val background = when {
            early -> R.drawable.widget_button_error
            kind == Button.Big -> R.drawable.widget_button_primary_big
            else -> R.drawable.widget_button_primary
        }
        button(views, R.id.action, label, kind, background, if (early) R.color.w_on_error else R.color.w_on_primary)
        val intent = if (early) {
            activity(MainActivity::class.java, Intent().putExtra(SessionNotification.EXTRA_GUIDE, true), 13)
        } else {
            PendingIntent.getBroadcast(
                context,
                14,
                Intent(context, NotificationActions::class.java).setAction(NotificationActions.ACTION_LOCK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        }
        views.setOnClickPendingIntent(R.id.action, intent)
    }

    private fun buttonWidth(label: String, kind: Button): Float {
        val paint = paint(sp(kind.text), 500, brand = false)
        return paint.measureText(label) + kind.side * 2
    }

    private fun start(plan: LockPlan): PendingIntent =
        activity(MainActivity::class.java, Intent().putExtra(EXTRA_PLAN, plan.encode()).setData(Uri.parse("brick://lock/${plan.encode()}")), 15)

    private fun activity(target: Class<*>, intent: Intent, code: Int): PendingIntent = PendingIntent.getActivity(
        context,
        code,
        intent.setClass(context, target).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun spoken(plan: LockPlan): String = when (plan) {
        is LockPlan.For -> context.getString(R.string.lock_for, spokenDuration(context, plan.durationMs))
        is LockPlan.Until -> context.getString(R.string.widget_lock_until, wake(plan))
    }

    private fun wake(plan: LockPlan.Until): String {
        val wall = LocalDate.now().atTime(plan.hour, plan.minute).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        return formatTime(context, wall)
    }

    private fun RemoteViews.text(id: Int, text: CharSequence?, sizeDp: Float?, ink: Int?) {
        if (text == null) {
            setViewVisibility(id, View.GONE)
            return
        }
        setViewVisibility(id, View.VISIBLE)
        setTextViewText(id, text)
        if (sizeDp != null) setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_DIP, sizeDp)
        if (ink != null) setColorStateList(id, "setTextColor", ink)
    }

    private fun RemoteViews.clock(id: Int, template: Int, durationMs: Long, ink: Int?) {
        val zone = ZoneId.systemDefault()
        val now = System.currentTimeMillis()
        val (before, after) = context.getString(template).split("%1\$s").let { it[0] to it.getOrElse(1) { "" } }
        setViewVisibility(id, View.VISIBLE)
        val (hm24, hm12) = patterns(locale)
        setCharSequence(id, "setFormat24Hour", quote(before) + hm24 + quote(after))
        setCharSequence(id, "setFormat12Hour", quote(before) + hm12 + quote(after))
        setString(id, "setTimeZone", IdleClock.zoneId(now, durationMs, zone))
        if (ink != null) setColorStateList(id, "setTextColor", ink)
    }

    private fun quote(text: String): String = if (text.isEmpty()) "" else "'" + text.replace("'", "''") + "'"

    private fun tileDrawable(tone: String, position: String): Int = when ("$tone$position") {
        "surfacetl" -> R.drawable.widget_tile_surface_tl
        "surfacetr" -> R.drawable.widget_tile_surface_tr
        "surfacebl" -> R.drawable.widget_tile_surface_bl
        "surfacebr" -> R.drawable.widget_tile_surface_br
        "surfacel" -> R.drawable.widget_tile_surface_l
        "surfacer" -> R.drawable.widget_tile_surface_r
        "surfacem" -> R.drawable.widget_tile_surface_m
        "nighttl" -> R.drawable.widget_tile_night_tl
        "nighttr" -> R.drawable.widget_tile_night_tr
        "nightbl" -> R.drawable.widget_tile_night_bl
        "nightbr" -> R.drawable.widget_tile_night_br
        "nightl" -> R.drawable.widget_tile_night_l
        "nightr" -> R.drawable.widget_tile_night_r
        else -> R.drawable.widget_tile_night_m
    }

    private fun mirror(position: String): String = if (!rtl) position else when (position) {
        "l" -> "r"
        "r" -> "l"
        "tl" -> "tr"
        "tr" -> "tl"
        "bl" -> "br"
        "br" -> "bl"
        else -> position
    }

    private fun sp(size: Float): Float = size * scale

    private fun px(dp: Float): Int = (dp * context.resources.displayMetrics.density).toInt()

    private fun fit(text: CharSequence, design: Float, availDp: Float, weight: Int = 400): Float {
        val size = sp(design)
        val paint = paint(100f, weight, brand = true)
        val widest = text.split('\n').maxOf { line -> measure(text, line, paint) } / 100f
        if (widest <= 0f) return size
        return minOf(size, availDp / widest).coerceAtLeast(MIN_TEXT)
    }

    private fun measure(full: CharSequence, line: String, paint: TextPaint): Float {
        val spans = (full as? Spanned)
        var width = 0f
        val start = full.toString().indexOf(line)
        line.forEachIndexed { i, char ->
            val ratio = spans?.getSpans(start + i, start + i + 1, RelativeSizeSpan::class.java)?.firstOrNull()?.sizeChange ?: 1f
            width += paint.measureText(char.toString()) * ratio
        }
        return width
    }

    private fun paint(size: Float, weight: Int, brand: Boolean): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(if (brand) Type.brand else Type.plain, weight, false)
        textSize = size
        fontFeatureSettings = "tnum"
    }

    private class Tile(val root: Int, val cap: Int, val value: Int, val rich: Int, val sub: Int)

    companion object {
        const val EXTRA_PLAN = "vadiole.brick.extra.PLAN"
        const val ONE_MAX_W = 130f
        const val TWO_MAX_W = 250f
        const val TALL_MIN_H = 150f
        private const val FONT_SCALE_CAP = 1.3f
        private const val SHAPE_INNER = 0.66f
        private const val PILL_SIDES = 48f
        private const val ROW_SIDES = 38f
        private const val MIN_TEXT = 11f
        private const val MIN_MS = 60_000L
        private const val MAX_MS = 24 * 60 * 60_000L
        private val TILES = listOf(
            Tile(R.id.tile0, R.id.cap0, R.id.value0, R.id.rich0, R.id.sub0),
            Tile(R.id.tile1, R.id.cap1, R.id.value1, R.id.rich1, R.id.sub1),
            Tile(R.id.tile2, R.id.cap2, R.id.value2, R.id.rich2, R.id.sub2),
            Tile(R.id.tile3, R.id.cap3, R.id.value3, R.id.rich3, R.id.sub3),
        )

        @Volatile
        private var patternCache: Triple<Locale, String, String>? = null

        private fun patterns(locale: Locale): Pair<String, String> {
            val cached = patternCache?.takeIf { it.first == locale } ?: Triple(locale, DateFormat.getBestDateTimePattern(locale, "Hm"), DateFormat.getBestDateTimePattern(locale, "hm")).also { patternCache = it }
            return cached.second to cached.third
        }

        fun units(text: String, ratio: Float): CharSequence {
            val spannable = SpannableString(text)
            var index = 0
            while (index < text.length) {
                val digit = Character.isDigit(text[index])
                var end = index
                if (digit) {
                    while (end < text.length && (Character.isDigit(text[end]) || text[end] == ':' || text[end] == ',' || text[end] == '.')) end++
                } else {
                    while (end < text.length && !Character.isDigit(text[end])) end++
                    if (text.substring(index, end).isNotBlank()) spannable.setSpan(RelativeSizeSpan(ratio), index, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                index = maxOf(end, index + 1)
            }
            return spannable
        }

        fun lines(text: String): String = text.replace(Regex("[ \\u00A0](?=[\\u2066\\u2069]*\\p{Nd})"), "\n")
    }
}
