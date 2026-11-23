package vadiole.brick.ui.undo

import android.annotation.SuppressLint
import android.content.Context
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.TextView
import vadiole.brick.R
import vadiole.brick.session.Preset
import vadiole.brick.ui.common.Copy
import vadiole.brick.ui.common.Palette
import vadiole.brick.ui.common.PrimaryButton
import vadiole.brick.ui.common.Screen
import vadiole.brick.ui.common.SwapText
import vadiole.brick.ui.common.Text
import vadiole.brick.ui.common.TEXT_HERO
import vadiole.brick.ui.common.balanced
import vadiole.brick.ui.common.body
import vadiole.brick.ui.common.capInsets
import vadiole.brick.ui.common.cappedSp
import vadiole.brick.ui.common.formatEnd
import vadiole.brick.ui.common.formatMinutes
import vadiole.brick.ui.common.hero
import vadiole.brick.ui.common.readingTime
import vadiole.brick.ui.common.spokenDuration
import vadiole.brick.ui.common.headline
import vadiole.brick.ui.common.trimToCaps
import java.text.NumberFormat

class UndoScreen(
    context: Context,
    minutes: Int,
    preset: Preset,
    onCancel: () -> Unit,
    private val onElapsed: () -> Unit,
    private val lead: Long = 0L,
) : Screen(context, Palette(night = true), Gravity.CENTER_VERTICAL) {
    private val numbers = NumberFormat.getIntegerInstance()
    private val ms = minutes * 60_000L
    private val none = !preset.rules.hasPauses
    private val heading = Text(context).headline(palette).apply {
        gravity = Gravity.CENTER
        text = context.getString(if (none) R.string.undo_title_none else R.string.undo_title, formatMinutes(context, minutes))
    }
    private val digit = SwapText(context) {
        hero(palette)
        setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, cappedSp(TEXT_HERO))
        setLineHeight(cappedSp(TEXT_HERO).toInt())
    }.apply { importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS }
    private val window = windowMs(this, minutes, preset)
    private val detail = Text(context).body(palette, palette.secondary).balanced().apply {
        gravity = Gravity.CENTER
        val until = context.getString(R.string.undo_until, formatEnd(context, System.currentTimeMillis() + lead + window + ms))
        text = if (none) until else until + " " + Copy.allowance(context, preset, ms)
    }
    private val cancel = PrimaryButton(context, palette, context.getString(R.string.undo_cancel)).apply {
        guarded = true
        setOnClickListener {
            stop()
            onCancel()
        }
    }
    private var endsAt = 0L
    private var shown = -1
    private var stopped = false
    private val tick = object : Runnable {
        override fun run() {
            if (stopped) return
            val left = endsAt - SystemClock.uptimeMillis()
            if (left <= 0) {
                onElapsed()
                return
            }
            val second = seconds(left)
            if (second != shown) {
                shown = second
                digit.show(numbers.format(second), animate = true)
            }
            postDelayed(this, left - (second - 1) * 1000L)
        }
    }

    init {
        content.add(heading)
        content.add(digit)
        content.add(detail)
        val caps = TextView(context).hero(palette).apply {
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, cappedSp(TEXT_HERO))
            setLineHeight(cappedSp(TEXT_HERO).toInt())
        }.capInsets()
        digit.trimToCaps(caps, above = 16, below = 16)
        bottom.add(cancel, top = 24)
        val spoken = spokenDuration(context, ms)
        val inSeconds = spokenDuration(context, window)
        accessibilityPaneTitle = context.getString(if (none) R.string.undo_announce_none else R.string.undo_announce, spoken, inSeconds)
        digit.show(numbers.format(seconds(window)), animate = false)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (stopped) return
        endsAt = SystemClock.uptimeMillis() + lead + window
        shown = seconds(window)
        postDelayed(tick, lead + window - (shown - 1) * 1000L)
    }

    override val primary: PrimaryButton get() = cancel

    override fun onLeave() = stop()

    private fun stop() {
        stopped = true
        removeCallbacks(tick)
    }

    @SuppressLint("AccessibilityFocus")
    override fun onShown() {
        cancel.performAccessibilityAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS, null)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(tick)
        super.onDetachedFromWindow()
    }

    override fun onBack(): Boolean {
        cancel.performClick()
        return true
    }

    companion object {
        private const val UNDO_MS = 5_000L
        private const val LONG_UNDO_MS = 10_000L
        private const val LONG_MINUTES = 8 * 60

        fun windowMs(view: View, minutes: Int, preset: Preset): Long =
            view.readingTime(if (!preset.rules.hasPauses || minutes >= LONG_MINUTES) LONG_UNDO_MS else UNDO_MS, controls = true)

        private fun seconds(ms: Long): Int = ((ms + 999) / 1000).toInt()
    }
}
