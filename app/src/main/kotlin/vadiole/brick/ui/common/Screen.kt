package vadiole.brick.ui.common

import android.content.Context
import android.graphics.Typeface
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.math.max

class Column(context: Context) : LinearLayout(context) {
    var insetLeft = 0
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
        }
    var insetRight = 0
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
        }
    private val margin = px(24f)
    private val wide = HashSet<View>()

    init {
        orientation = VERTICAL
    }

    fun add(view: View, top: Int = 0, full: Boolean = false, height: Int = LayoutParams.WRAP_CONTENT): View {
        addView(view, LayoutParams(LayoutParams.MATCH_PARENT, height).apply { topMargin = if (top == 0) 0 else px(top.toFloat()) })
        if (full) wide += view
        return view
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val centred = max(0, (width - px(CONTENT_WIDTH)) / 2)
        val left = max(margin + insetLeft, centred)
        val right = max(margin + insetRight, centred)
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            val params = child.layoutParams as LayoutParams
            if (child in wide) {
                params.leftMargin = 0
                params.rightMargin = 0
                (child as? DurationRoller)?.apply {
                    sideInsetLeft = insetLeft
                    sideInsetRight = insetRight
                }
            } else {
                params.leftMargin = left
                params.rightMargin = right
            }
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }
}

open class Screen(context: Context, val palette: Palette, align: Int) : LinearLayout(context) {
    val scroll = ScrollView(context).apply {
        isFillViewport = true
        isVerticalScrollBarEnabled = false
        defaultFocusHighlightEnabled = false
        overScrollMode = OVER_SCROLL_IF_CONTENT_SCROLLS
        clipToPadding = false
        isVerticalFadingEdgeEnabled = true
        setFadingEdgeLength(px(40f))
    }
    val content = Column(context).apply { gravity = align }
    val bottom = Column(context)
    private val bottomGap = px(24f)
    var topGap = 0
        set(value) {
            field = value
            requestApplyInsets()
        }

    init {
        orientation = VERTICAL
        scroll.addView(content, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(scroll, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
        addView(bottom, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        setOnApplyWindowInsetsListener { _, insets ->
            val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            setPadding(0, bars.top, 0, 0)
            content.setPadding(0, topGap, 0, 0)
            bottom.setPadding(0, 0, 0, bars.bottom + bottomGap)
            content.insetLeft = bars.left
            content.insetRight = bars.right
            bottom.insetLeft = bars.left
            bottom.insetRight = bars.right
            insets
        }
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean = isEnabled && super.dispatchTouchEvent(event)

    open val title: CharSequence? get() = null

    open val primary: PrimaryButton? get() = null

    fun parts(keep: View?): List<View> = if (keep == null) listOf(this) else listOf(scroll) + (0 until bottom.childCount).map(bottom::getChildAt).filter { it !== keep }

    open fun onShown() = Unit

    open fun onLeave() = Unit

    open fun onBack(): Boolean = false
}

internal fun TextView.styled(palette: Palette, size: Float, color: Int = palette.text, weight: Typeface = Typeface.DEFAULT, lineHeight: Float = 0f) = apply {
    setTextColor(color)
    setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, sp(size))
    typeface = weight
    includeFontPadding = false
    fontFeatureSettings = "tnum"
    if (lineHeight > 0f) setLineHeight(sp(lineHeight).toInt())
    phrased()
}

internal fun TextView.title(palette: Palette) = styled(palette, TEXT_TITLE, weight = fontSemibold, lineHeight = 34f).apply {
    letterSpacing = -0.01f
    breakStrategy = android.graphics.text.LineBreaker.BREAK_STRATEGY_BALANCED
}

internal fun TextView.headline(palette: Palette) = styled(palette, TEXT_HEADLINE, weight = fontMedium, lineHeight = 28f).apply {
    letterSpacing = -0.01f
    breakStrategy = android.graphics.text.LineBreaker.BREAK_STRATEGY_BALANCED
}

internal fun TextView.body(palette: Palette, color: Int = palette.text) = styled(palette, TEXT_BODY, color, lineHeight = 24f)

internal fun TextView.rule(palette: Palette) = styled(palette, TEXT_CONTROL, palette.secondary, lineHeight = 20f)

internal fun TextView.balanced() = apply { breakStrategy = android.graphics.text.LineBreaker.BREAK_STRATEGY_BALANCED }

internal fun TextView.secondary(palette: Palette) = styled(palette, TEXT_SECONDARY, palette.secondary, lineHeight = 18f)

internal fun TextView.hero(palette: Palette) = apply {
    setTextColor(palette.text)
    typeface = Typeface.DEFAULT
    includeFontPadding = false
    fontFeatureSettings = "tnum"
    letterSpacing = -0.02f
    maxLines = 1
    gravity = Gravity.CENTER
    textAlignment = View.TEXT_ALIGNMENT_GRAVITY
}

internal fun TextView.fitHero(sample: String, width: Int) {
    val max = cappedSp(TEXT_HERO)
    val min = sp(48f).coerceAtMost(max)
    var size = max
    val probe = android.text.TextPaint(paint)
    probe.textSize = size
    while (size > min && probe.measureText(sample) > width) {
        size -= sp(1f)
        probe.textSize = size
    }
    setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, max(size, min))
    setLineHeight(max(size, min).toInt())
}

internal fun TextView.capInsets(): IntArray {
    val probe = TextView(context)
    probe.includeFontPadding = false
    probe.typeface = typeface
    probe.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, textSize)
    probe.setLineHeight(lineHeight)
    probe.text = "0"
    val unspecified = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
    probe.measure(unspecified, unspecified)
    probe.layout(0, 0, probe.measuredWidth, probe.measuredHeight)
    val bounds = android.graphics.Rect()
    probe.paint.getTextBounds("0", 0, 1, bounds)
    val baseline = probe.baseline
    return intArrayOf(baseline + bounds.top, probe.measuredHeight - baseline)
}

internal fun View.trimToCaps(insets: IntArray, above: Int, below: Int) {
    val params = layoutParams as? LinearLayout.LayoutParams ?: return
    val top = px(above.toFloat()) - insets[0]
    val bottom = px(below.toFloat()) - insets[1]
    if (params.topMargin == top && params.bottomMargin == bottom) return
    params.topMargin = top
    params.bottomMargin = bottom
    layoutParams = params
}

