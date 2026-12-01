package vadiole.coma.ui

import android.content.Context
import android.os.SystemClock
import android.text.Spannable
import android.text.Spanned
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.LinearLayout
import android.widget.TextView
import vadiole.coma.R
import vadiole.coma.ui.common.Colors
import vadiole.coma.ui.common.Maker
import vadiole.coma.ui.common.RoundDrawable
import vadiole.coma.ui.common.Sheet
import vadiole.coma.ui.common.StepList
import vadiole.coma.ui.common.Type
import vadiole.coma.ui.common.boldSpan
import vadiole.coma.ui.common.dp
import vadiole.coma.ui.common.formatCountdown
import vadiole.coma.ui.common.formatEnd
import vadiole.coma.ui.common.linear
import vadiole.coma.ui.common.setTextWithLink
import vadiole.coma.ui.common.text

class FullScreenTimerSheet(context: Context, colors: Colors, restricted: Boolean, onAppInfo: () -> Unit, onOpen: () -> Unit) : Sheet(context, colors, Maker.current.overlayTitle) {
    private val mini = MiniLock(context, Colors.lock(context))

    init {
        header(context.getText(Maker.current.overlayTitle), context.getText(R.string.overlay_body))
        intro.addView(mini, 0, linear(dp(112), dp(168), gravity = Gravity.CENTER_HORIZONTAL, bottom = dp(16)))
        val steps = StepList(context, colors)
        Maker.current.overlay.forEach { steps.step(context.getText(it)) }
        detail.addView(steps, linear(MATCH_PARENT, WRAP_CONTENT))
        if (restricted) {
            val note = text(context, Type.bodySmall, colors.onSurfaceVariant)
            val allow = context.getString(R.string.overlay_restricted_allow)
            note.setTextWithLink(context.getString(R.string.overlay_restricted, "%1\$s", allow), context.getString(R.string.overlay_restricted_app_info), colors.primary, onAppInfo)
            val shown = note.text as Spannable
            val at = shown.indexOf(allow)
            if (at >= 0) shown.setSpan(boldSpan(), at, at + allow.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            detail.addView(note, linear(MATCH_PARENT, WRAP_CONTENT, top = dp(12)))
        }
        actions(R.string.overlay_open, onOpen)
    }

    override fun arrange(short: Boolean) {
        mini.visibility = if (short) GONE else VISIBLE
        super.arrange(short)
    }

    private class MiniLock(context: Context, colors: Colors) : LinearLayout(context) {
        private val timer = fixed(text(context, Type.hero, colors.onSurface), TIMER, TIMER_LINE)
        private val started = SystemClock.elapsedRealtime()
        private val tick = object : Runnable {
            override fun run() {
                val passed = SystemClock.elapsedRealtime() - started
                val left = DEMO_MS - passed % DEMO_MS
                timer.text = formatCountdown(left)
                postDelayed(this, (left - 1) % 1000L + 1L)
            }
        }

        init {
            orientation = VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = RoundDrawable(colors.surface, dp(24f), smooth = true).apply {
                stroke = dp(1f)
                strokeColor = colors.outlineVariant
            }
            setPadding(dp(10), dp(12), dp(10), dp(10))
            contentDescription = context.getString(R.string.overlay_preview)
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
            val until = fixed(text(context, Type.bodySmall, colors.onSurfaceVariant), UNTIL, UNTIL_LINE).apply {
                text = context.getString(R.string.locked_until, formatEnd(context, System.currentTimeMillis() + DEMO_MS))
            }
            val pill = fixed(text(context, Type.labelSmall, colors.onSecondaryContainer, R.string.emergency_pause), PILL, PILL).apply {
                gravity = Gravity.CENTER
                textAlignment = TEXT_ALIGNMENT_CENTER
                background = RoundDrawable(colors.secondaryContainer, dp(11f))
                maxLines = 1
            }
            timer.maxLines = 1
            addView(View(context), linear(height = 0, weight = 1f))
            addView(timer, linear(WRAP_CONTENT, WRAP_CONTENT))
            addView(until, linear(WRAP_CONTENT, WRAP_CONTENT, top = dp(4)))
            addView(View(context), linear(height = 0, weight = 1f))
            addView(pill, linear(MATCH_PARENT, dp(22)))
            for (index in 0 until childCount) getChildAt(index).importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        }

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            tick.run()
        }

        override fun onDetachedFromWindow() {
            removeCallbacks(tick)
            super.onDetachedFromWindow()
        }

        private fun fixed(view: TextView, size: Float, line: Float): TextView = view.apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, size)
            setPadding(0, 0, 0, 0)
            lineHeight = dp(line.toInt())
            letterSpacing = if (size == TIMER) -0.02f else 0f
        }

        private companion object {
            const val DEMO_MS = 95 * 60_000L
            const val TIMER = 26f
            const val TIMER_LINE = 32f
            const val UNTIL = 9f
            const val UNTIL_LINE = 12f
            const val PILL = 8f
        }
    }
}
