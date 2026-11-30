package vadiole.coma.ui.undo

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.text.LineBreaker
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.FrameLayout
import android.widget.LinearLayout
import vadiole.coma.ComaApp
import vadiole.coma.R
import vadiole.coma.session.LockPlan
import vadiole.coma.session.Pending
import vadiole.coma.session.Preset
import vadiole.coma.session.UndoWindow
import vadiole.coma.ui.common.formatEnd
import vadiole.coma.ui.common.say
import vadiole.coma.ui.common.sayDuration
import vadiole.coma.ui.common.spokenDuration
import vadiole.coma.ui.kit.ActionButton
import vadiole.coma.ui.kit.Colors
import vadiole.coma.ui.kit.CookieDrawable
import vadiole.coma.ui.kit.ListGroup
import vadiole.coma.ui.kit.Motion
import vadiole.coma.ui.kit.Scaffold
import vadiole.coma.ui.kit.Screen
import vadiole.coma.ui.kit.Type
import vadiole.coma.ui.kit.dp
import vadiole.coma.ui.kit.linear
import vadiole.coma.ui.kit.swap
import vadiole.coma.ui.kit.text
import vadiole.coma.ui.start.Levels
import java.text.NumberFormat
import java.util.Calendar

class UndoScreen(
    context: Context,
    colors: Colors,
    private val pending: Pending,
    private val busy: () -> Boolean,
    private val onCancel: () -> Unit,
    private val onDone: () -> Unit,
) : Screen(context, colors, R.string.undo_cancel) {
    private val numbers = NumberFormat.getIntegerInstance()
    private val until = pending.plan as? LockPlan.Until
    private val shape = View(context).apply { background = CookieDrawable(colors.primaryContainer) }
    private val turn = Motion.spatialDefault.animator(0.05f) { shape.rotation = it }
    private val digit = text(context, Type.hero, colors.onPrimaryContainer).apply {
        gravity = Gravity.CENTER
        textAlignment = TEXT_ALIGNMENT_CENTER
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    private val box: FrameLayout
    private val cancel = ActionButton(context, colors, ActionButton.Kind.Tonal, ActionButton.Size.Medium, R.string.undo_cancel)
    private var shown = -1
    private var beats = 0
    private var finished = false
    private val tick = object : Runnable {
        override fun run() {
            if (finished) return
            val left = pending.leftMs(SystemClock.elapsedRealtime())
            if (left <= 0L) {
                if (busy()) {
                    postDelayed(this, RETRY_MS)
                    return
                }
                finished = true
                onDone()
                return
            }
            show(seconds(left), animate = true)
            postDelayed(this, (left - 1) % 1000L + 1L)
        }
    }

    init {
        val page = Scaffold(context, colors, fill = true)
        val column = page.column
        column.addView(View(context), linear(height = 0, weight = 1f))
        val duration = sayDuration(context, pending.durationMs)
        val title = text(context, Type.headlineMedium, colors.onSurface).apply {
            text = if (until != null) context.getString(R.string.undo_title_until, untilText()) else context.say(R.string.undo_title, duration)
            gravity = Gravity.CENTER
            textAlignment = TEXT_ALIGNMENT_CENTER
            breakStrategy = LineBreaker.BREAK_STRATEGY_BALANCED
        }
        column.addView(title, linear(top = dp(24)))
        box = FrameLayout(context)
        box.addView(shape, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        box.addView(digit, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER))
        column.addView(box, linear(dp(SHAPE), dp(SHAPE), gravity = Gravity.CENTER_HORIZONTAL, top = dp(32)))
        column.addView(View(context), linear(height = 0, weight = 1f))
        val details = ListGroup(context, colors)
        if (until != null) {
            details.row(duration, lead = R.drawable.ic_timer)
        } else {
            details.row(context.getString(R.string.until, formatEnd(context, pending.endAt)), lead = R.drawable.ic_schedule)
        }
        val strict = ComaApp.engine.strict
        if (pending.preset.rules.hasPauses) {
            val rule = Levels.rule(context, pending.preset)
            details.row(context.getString(R.string.emergency_pause), if (strict) context.say(R.string.start_line_strict, rule) else rule, lead = R.drawable.ic_pause_circle)
        } else {
            details.row(context.getString(R.string.no_emergency_pause), context.getString(if (strict) R.string.undo_calls_strict else R.string.undo_calls), lead = R.drawable.ic_pause_circle, crossed = true)
        }
        column.addView(details, linear(top = dp(32)))
        cancel.setOnClickListener { cancel() }
        page.actions.add(cancel)
        addView(page, MATCH_PARENT, MATCH_PARENT)
        val window = spokenDuration(context, pending.windowMs)
        accessibilityPaneTitle = when {
            until != null -> context.getString(R.string.undo_announce_until, untilText(), window)
            pending.preset.rules.hasPauses -> context.getString(R.string.undo_announce, spokenDuration(context, pending.durationMs), window)
            else -> context.getString(R.string.undo_announce_none, spokenDuration(context, pending.durationMs), window)
        }
        show(seconds(pending.leftMs(SystemClock.elapsedRealtime())).coerceAtLeast(1), animate = false)
    }

    private fun untilText(): String {
        val plan = until ?: return ""
        val now = System.currentTimeMillis()
        val at = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, plan.hour)
            set(Calendar.MINUTE, plan.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now) add(Calendar.DAY_OF_MONTH, 1)
        }
        return formatEnd(context, at.timeInMillis, now)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val short = MeasureSpec.getSize(heightMeasureSpec) < dp(SHORT_HEIGHT)
        val size = dp(if (short) SHAPE_SHORT else SHAPE)
        val params = box.layoutParams as LinearLayout.LayoutParams
        params.width = size
        params.height = size
        params.topMargin = dp(if (short) 8 else 32)
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    fun cancel() {
        if (finished) return
        finished = true
        removeCallbacks(tick)
        onCancel()
    }

    private fun show(second: Int, animate: Boolean) {
        if (second == shown) return
        val first = shown < 0
        shown = second
        val value = numbers.format(second)
        if (animate && !first) {
            digit.swap(value)
            beats++
            turn.animateTo(beats * TURN)
        } else {
            digit.text = value
        }
    }

    @SuppressLint("AccessibilityFocus")
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (finished) return
        removeCallbacks(tick)
        tick.run()
        post { cancel.performAccessibilityAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS, null) }
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(tick)
        super.onDetachedFromWindow()
    }

    companion object {
        private const val SHAPE = 220
        private const val SHAPE_SHORT = 128
        private const val SHORT_HEIGHT = 560
        private const val TURN = 40f
        private const val RETRY_MS = 16L

        fun windowMs(context: Context, durationMs: Long, preset: Preset): Long {
            val base = UndoWindow.windowMs(durationMs, preset)
            val manager = context.getSystemService(AccessibilityManager::class.java)
            return manager.getRecommendedTimeoutMillis(base.toInt(), AccessibilityManager.FLAG_CONTENT_CONTROLS or AccessibilityManager.FLAG_CONTENT_TEXT).toLong()
        }

        private fun seconds(ms: Long): Int = ((ms + 999) / 1000).toInt()
    }
}
