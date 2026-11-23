package vadiole.brick.ui.start

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.text.Layout
import android.text.SpannableString
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.view.Gravity
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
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
import vadiole.brick.ui.undo.UndoScreen
import java.text.NumberFormat
import kotlin.math.max

class StartScreen(
    context: Context,
    palette: Palette,
    minutes: Int,
    preset: Preset,
    after: String?,
    private val onLock: (minutes: Int, preset: Preset) -> Unit,
) : Screen(context, palette, Gravity.TOP) {
    private var preset = preset
    private val numbers = NumberFormat.getIntegerInstance()

    private val afterLine = Text(context).secondary(palette).apply {
        text = after.orEmpty()
        visibility = if (after.isNullOrEmpty()) GONE else VISIBLE
    }
    private val heading = Text(context).secondary(palette).apply {
        setText(R.string.start_pauses)
        typeface = fontMedium
        isAllCaps = true
        letterSpacing = 0.08f
        if (Build.VERSION.SDK_INT >= 34) importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO else isAccessibilityHeading = true
    }
    private val levels = SegmentedControl(
        context,
        palette,
        Presets.all.map { context.getString(it.name) },
        Presets.all.indexOf(preset).coerceAtLeast(0),
    ).apply {
        groupTitle = context.getString(R.string.start_pauses)
        pillColor = palette.raised
        pillInk = palette.text
        onSelected = { index ->
            this@StartScreen.preset = Presets.all[index]
            render(levelChanged = true)
        }
    }
    private val allowance = SwapText(context) { rule(palette) }
    private val how = Text(context).secondary(palette).apply { text = Copy.howToPause(context) }
    private val final = Text(context).secondary(palette).apply { setText(R.string.start_final) }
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
    private val minuteTick = Runnable { render(levelChanged = false) }

    var fromUndo = false
    private var pinned = true

    val minutes: Int get() = roller.value
    override val primary: PrimaryButton get() = button
    val selected: Preset get() = preset

    init {
        topGap = px(40f)
        content.add(afterLine)
        content.add(heading, top = if (after.isNullOrEmpty()) 0 else 24)
        content.add(levels, top = 8)
        content.add(allowance, top = 16)
        content.add(final, top = 16)
        content.add(how, top = 8)
        content.addView(View(context), LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
        content.add(duration, top = 40)
        content.add(until, top = 4)
        content.add(roller, top = 16, full = true)
        bottom.add(button, top = 24)
        accessibilityPaneTitle = Copy.appName(context)
        render(levelChanged = false)
        scroll.setOnScrollChangeListener { _, _, y, _, _ -> pinned = y >= maxScroll() }
        val keepPinned = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> if (pinned) scroll.scrollTo(0, maxScroll()) }
        content.addOnLayoutChangeListener(keepPinned)
        scroll.addOnLayoutChangeListener(keepPinned)
    }

    private fun maxScroll(): Int = max(0, content.height - scroll.height + scroll.paddingTop + scroll.paddingBottom)

    @SuppressLint("AccessibilityFocus")
    override fun onShown() {
        if (fromUndo) button.performAccessibilityAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS, null)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        render(levelChanged = false)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(minuteTick)
        super.onDetachedFromWindow()
    }

    private fun endText(minutes: Int) = formatEnd(context, System.currentTimeMillis() + UndoScreen.windowMs(this, minutes, preset) + minutes * 60_000L)

    private fun render(levelChanged: Boolean) {
        val minutes = roller.value
        val ms = minutes * 60_000L
        val text = formatMinutes(context, minutes)
        duration.text = units(text)
        until.text = context.getString(R.string.start_until, endText(minutes))
        button.title = context.getString(if (preset.rules.hasPauses) R.string.start_lock_for else R.string.start_lock_for_none, text)
        val reserve = Presets.all.map { Copy.allowanceParagraph(context, it, ms) }
        if (reserve != allowance.reserve) allowance.reserve = reserve
        allowance.show(Copy.allowanceParagraph(context, preset, ms), animate = levelChanged)
        how.visibility = if (preset.rules.hasPauses) VISIBLE else INVISIBLE
        roller.stateDescription = roller.describe?.invoke(minutes)
        removeCallbacks(minuteTick)
        if (isAttachedToWindow) postDelayed(minuteTick, 60_000L - (System.currentTimeMillis() + UndoScreen.windowMs(this, minutes, preset)) % 60_000L)
    }

    private class DurationTitle(context: Context, palette: Palette) : TextView(context) {
        private val widest = units(formatMinutes(context, 1435))
        private var fittedFor = -1

        init {
            styled(palette, TEXT_DURATION)
            letterSpacing = -0.02f
            fontFeatureSettings = "pnum"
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
                while (size > min && Layout.getDesiredWidth(widest, probe) > width - paddingLeft - paddingRight) {
                    size -= sp(0.5f)
                    probe.textSize = size
                }
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, max(size, min))
                setLineHeight(max(size, min).toInt())
            }
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        }
    }

    private companion object {
        fun units(text: String): CharSequence {
            val spanned = SpannableString(text)
            var i = 0
            while (i < text.length) {
                if (text[i].isDigit()) {
                    i++
                    continue
                }
                val from = i
                while (i < text.length && !text[i].isDigit()) i++
                spanned.setSpan(RelativeSizeSpan(0.5f), from, i, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            return spanned
        }
    }
}
