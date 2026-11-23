package vadiole.brick.ui.start

import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import vadiole.brick.R
import vadiole.brick.session.Preset
import vadiole.brick.session.Presets
import vadiole.brick.ui.common.Copy
import vadiole.brick.ui.common.DurationRoller
import vadiole.brick.ui.common.Palette
import vadiole.brick.ui.common.PrimaryButton
import vadiole.brick.ui.common.Screen
import vadiole.brick.ui.common.SegmentedControl
import vadiole.brick.ui.common.SwapText
import vadiole.brick.ui.common.Text
import vadiole.brick.ui.common.TEXT_DURATION
import vadiole.brick.ui.common.body
import vadiole.brick.ui.common.cappedSp
import vadiole.brick.ui.common.formatEnd
import vadiole.brick.ui.common.formatMinutes
import vadiole.brick.ui.common.px
import vadiole.brick.ui.common.secondary
import vadiole.brick.ui.common.sp
import vadiole.brick.ui.common.spokenDuration
import vadiole.brick.ui.common.fontMedium
import vadiole.brick.ui.common.rule
import vadiole.brick.ui.common.styled
import java.text.NumberFormat
import kotlin.math.max

class StartScreen(
    context: Context,
    palette: Palette,
    minutes: Int,
    preset: Preset,
    private val onLock: (minutes: Int, preset: Preset) -> Unit,
) : Screen(context, palette, Gravity.TOP) {
    private var preset = preset
    private val numbers = NumberFormat.getIntegerInstance()

    private val heading = TextView(context).secondary(palette).apply {
        setText(R.string.start_pauses)
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    private val levels = SegmentedControl(
        context,
        palette,
        Presets.all.map { context.getString(it.name) },
        Presets.all.indexOf(preset).coerceAtLeast(0),
    ).apply {
        groupTitle = context.getString(R.string.start_pauses)
        onSelected = { index ->
            this@StartScreen.preset = Presets.all[index]
            render(levelChanged = true)
        }
    }
    private val rules = Rules(context, palette)
    private val duration = DurationTitle(context, palette)
    private val until = TextView(context).body(palette, palette.secondary).apply {
        gravity = Gravity.CENTER
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    private val roller = DurationRoller(context, palette).apply {
        setValue(minutes)
        label = { m ->
            when {
                m % 60 == 0 -> context.getString(R.string.duration_hours, m / 60)
                m < 60 -> numbers.format(m)
                else -> context.getString(R.string.roller_hours_minutes, m / 60, m % 60)
            }
        }
        describe = { m -> context.getString(R.string.roller_state, spokenDuration(context, m * 60_000L), endText(m)) }
        stopActionLabel = { m -> context.getString(R.string.roller_set_to, spokenDuration(context, m * 60_000L)) }
        contentDescription = context.getString(R.string.roller_label)
        onValueChanged = { render(levelChanged = false) }
    }
    private val button = PrimaryButton(context, palette, "", fill = palette.accent, ink = palette.lightInk).apply {
        guarded = true
        animateTitle = false
        setOnClickListener { onLock(roller.value, this@StartScreen.preset) }
    }
    private val minuteTick = object : Runnable {
        override fun run() {
            render(levelChanged = false)
            postDelayed(this, 60_000L - System.currentTimeMillis() % 60_000L)
        }
    }

    val minutes: Int get() = roller.value
    val selected: Preset get() = preset

    init {
        topGap = px(40f)
        content.add(heading)
        content.add(levels, top = 8)
        content.add(rules, top = 16)
        content.addView(View(context), LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
        content.add(duration, top = 40)
        content.add(until, top = 4)
        content.add(roller, top = 16, full = true)
        bottom.add(button, top = 24)
        render(levelChanged = false)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        minuteTick.run()
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(minuteTick)
        super.onDetachedFromWindow()
    }

    private fun endText(minutes: Int) = formatEnd(context, System.currentTimeMillis() + minutes * 60_000L)

    private fun render(levelChanged: Boolean) {
        val minutes = roller.value
        val ms = minutes * 60_000L
        val text = formatMinutes(context, minutes)
        duration.text = text
        until.text = context.getString(R.string.start_until, endText(minutes))
        button.title = context.getString(R.string.start_lock_for, text)
        rules.reserve = Presets.all.map { Copy.allowanceParagraph(context, it, ms) to it.rules.hasPauses }
        rules.show(Copy.allowanceParagraph(context, preset, ms), preset.rules.hasPauses, animate = levelChanged)
        roller.stateDescription = roller.describe?.invoke(minutes)
    }

    private class DurationTitle(context: Context, palette: Palette) : TextView(context) {
        private val widest = formatMinutes(context, 1435)
        private var fittedFor = -1

        init {
            styled(palette, TEXT_DURATION, weight = fontMedium)
            letterSpacing = -0.02f
            maxLines = 1
            gravity = Gravity.CENTER
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        }

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val width = MeasureSpec.getSize(widthMeasureSpec)
            if (width != fittedFor && width > 0) {
                fittedFor = width
                val max = cappedSp(TEXT_DURATION)
                val min = sp(20f).coerceAtMost(max)
                var size = max
                val probe = android.text.TextPaint(paint)
                probe.textSize = size
                while (size > min && probe.measureText(widest) > width - paddingLeft - paddingRight) {
                    size -= sp(0.5f)
                    probe.textSize = size
                }
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, max(size, min))
                setLineHeight(max(size, min).toInt())
            }
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        }
    }

    private class Rules(context: Context, palette: Palette) : ViewGroup(context) {
        private val allowance = SwapText(context) { rule(palette) }
        private val how = Text(context).rule(palette).apply { text = Copy.howToPause(context) }
        private val final = Text(context).rule(palette).apply { setText(R.string.start_final) }
        private val probe = Text(context).rule(palette).apply { layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT) }
        private val gap = final.lineHeight / 2
        private var hasHow = true
        var reserve: List<Pair<String, Boolean>> = emptyList()
            set(value) {
                if (field == value) return
                field = value
                requestLayout()
            }

        init {
            addView(allowance)
            addView(how)
            addView(final)
        }

        fun show(text: String, pauses: Boolean, animate: Boolean) {
            allowance.show(text, animate)
            if (hasHow != pauses) {
                hasHow = pauses
                how.visibility = if (pauses) VISIBLE else GONE
                requestLayout()
            }
        }

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val width = MeasureSpec.getSize(widthMeasureSpec)
            val exact = MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY)
            val free = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
            allowance.measure(exact, free)
            how.measure(exact, free)
            final.measure(exact, free)
            var current = allowance.measuredHeight + gap + final.measuredHeight
            if (hasHow) current += gap + how.measuredHeight
            var reserved = 0
            for ((text, pauses) in reserve) {
                probe.text = text
                probe.measure(exact, free)
                var h = probe.measuredHeight + gap + final.measuredHeight
                if (pauses) h += gap + how.measuredHeight
                reserved = max(reserved, h)
            }
            setMeasuredDimension(width, max(current, reserved))
        }

        override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
            var y = 0
            allowance.layout(0, y, width, y + allowance.measuredHeight)
            y += allowance.measuredHeight + gap
            if (hasHow) {
                how.layout(0, y, width, y + how.measuredHeight)
                y += how.measuredHeight + gap
            }
            final.layout(0, y, width, y + final.measuredHeight)
        }
    }
}
