package vadiole.coma.ui.common

import android.content.Context
import android.graphics.Insets
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import vadiole.coma.R

class Column(context: Context) : LinearLayout(context) {
    var limit = MAX_WIDTH
        set(value) {
            field = value
            requestLayout()
        }

    private var bars = Insets.NONE

    init {
        orientation = VERTICAL
        onBars {
            bars = it
            requestLayout()
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(capped(widthMeasureSpec, bars, limit), heightMeasureSpec)
    }

    companion object {
        const val MAX_WIDTH = 560
        const val WIDE_WIDTH = 840
    }
}

class Row(context: Context) : LinearLayout(context) {
    init {
        isBaselineAligned = false
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        val height = MeasureSpec.makeMeasureSpec(measuredHeight - paddingTop - paddingBottom, MeasureSpec.EXACTLY)
        for (index in 0 until childCount) {
            val child = getChildAt(index)
            child.measure(MeasureSpec.makeMeasureSpec(child.measuredWidth, MeasureSpec.EXACTLY), height)
        }
    }
}

class Scroller(context: Context, child: View) : ScrollView(context) {
    init {
        id = R.id.scroll
        isVerticalScrollBarEnabled = false
        isFocusable = false
        clipToPadding = false
        isVerticalFadingEdgeEnabled = true
        setFadingEdgeLength(dp(FADE))
        addView(child, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.CENTER_HORIZONTAL))
    }

    override fun shouldDelayChildPressedState() = false

    override fun getTopFadingEdgeStrength() = 0f

    private companion object {
        const val FADE = 24
    }
}

class Split(context: Context, private val start: View, private val end: View, private val gap: Int) : android.view.ViewGroup(context) {
    private var stacked = false

    init {
        addView(start)
        addView(end)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val inner = width - paddingLeft - paddingRight
        val free = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        val most = MeasureSpec.makeMeasureSpec(inner, MeasureSpec.AT_MOST)
        val shown = end.visibility != GONE
        if (shown) end.measure(most, free)
        val endWidth = if (shown) end.measuredWidth + gap else 0
        start.measure(free, free)
        stacked = shown && start.measuredWidth + endWidth > inner && end.measuredWidth > inner / 2
        val room = if (stacked) inner else (inner - endWidth).coerceAtLeast(0)
        start.measure(MeasureSpec.makeMeasureSpec(room, MeasureSpec.AT_MOST), free)
        val content = when {
            !shown -> start.measuredHeight
            stacked -> start.measuredHeight + gap + end.measuredHeight
            else -> maxOf(start.measuredHeight, end.measuredHeight)
        }
        setMeasuredDimension(width, maxOf(content + paddingTop + paddingBottom, suggestedMinimumHeight))
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
        val left = paddingLeft
        val right = r - l - paddingRight
        val top = paddingTop
        val bottom = b - t - paddingBottom
        if (stacked) {
            val y = top + (bottom - top - start.measuredHeight - gap - end.measuredHeight) / 2
            place(start, if (rtl) right - start.measuredWidth else left, y)
            place(end, if (rtl) left else right - end.measuredWidth, y + start.measuredHeight + gap)
        } else {
            place(start, if (rtl) right - start.measuredWidth else left, top + (bottom - top - start.measuredHeight) / 2)
            if (end.visibility != GONE) {
                place(end, if (rtl) left else right - end.measuredWidth, top + (bottom - top - end.measuredHeight) / 2)
            }
        }
    }

    private fun place(view: View, x: Int, y: Int) = view.layout(x, y, x + view.measuredWidth, y + view.measuredHeight)
}

class Reveal(context: Context, private val child: View, private val gap: Int) : android.view.ViewGroup(context) {
    private var shown = false
    private var fraction = 0f
    private val spring = Motion.spatialDefault.animator(0.002f) { place(it) }

    init {
        addView(child)
        child.visibility = INVISIBLE
    }

    fun show(value: Boolean, animate: Boolean) {
        if (shown == value) return
        shown = value
        val target = if (value) 1f else 0f
        if (animate) spring.animateTo(target) else {
            spring.snapTo(target)
            place(target)
        }
    }

    private fun place(value: Float) {
        fraction = value.coerceAtLeast(0f)
        child.alpha = fraction.coerceAtMost(1f)
        child.visibility = if (fraction > 0f) VISIBLE else INVISIBLE
        requestLayout()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        child.measure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED))
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), ((gap + child.measuredHeight) * fraction).toInt())
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        child.layout(0, gap, child.measuredWidth, gap + child.measuredHeight)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        val settled = if (shown) 1f else 0f
        spring.snapTo(settled)
        place(settled)
    }
}

class Actions(context: Context) : LinearLayout(context) {
    private var bars = Insets.NONE
    private val buttons = ArrayList<View>()
    private var row = false

    var pinned = true
        set(value) {
            field = value
            pad()
        }

    init {
        orientation = VERTICAL
        visibility = GONE
        onBars {
            bars = it
            pad()
        }
        pad()
    }

    fun add(button: View): View {
        buttons += button
        arrange()
        visibility = VISIBLE
        return button
    }

    private fun arrange() {
        removeAllViews()
        if (row) {
            orientation = HORIZONTAL
            gravity = Gravity.END
            buttons.asReversed().forEachIndexed { index, button -> addView(button, linear(WRAP_CONTENT, WRAP_CONTENT, start = if (index == 0) 0 else dp(GAP))) }
        } else {
            orientation = VERTICAL
            gravity = Gravity.NO_GRAVITY
            buttons.forEachIndexed { index, button -> addView(button, linear(top = if (index == 0) 0 else dp(STACK_GAP))) }
        }
        pad()
    }

    private fun pad() {
        val bottom = if (pinned) bars.bottom else 0
        setPadding(dp(16), dp(if (row) 16 else 24), dp(16), dp(16) + bottom)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val configuration = resources.configuration
        val short = configuration.screenWidthDp >= SHORT_MIN_WIDTH && configuration.screenHeightDp < SHORT_MAX_HEIGHT
        if (short != row) {
            row = short
            arrange()
        }
        super.onMeasure(capped(widthMeasureSpec, bars, Column.MAX_WIDTH), heightMeasureSpec)
    }

    private companion object {
        const val GAP = 8
        const val STACK_GAP = 4
        const val SHORT_MIN_WIDTH = 600
        const val SHORT_MAX_HEIGHT = 480
    }
}

class Scaffold(context: Context, private val colors: Colors, val bar: TopBar? = null, scroll: Boolean = true, fill: Boolean = false) : LinearLayout(context) {
    val column = Column(context).apply {
        setPadding(dp(16), 0, dp(16), 0)
        clipToPadding = false
        clipChildren = false
    }
    val actions = Actions(context)
    private val scroller: Scroller? = if (scroll) Scroller(context, column).apply { isFillViewport = fill } else null
    private var bars = Insets.NONE

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setBackgroundColor(colors.surface)
        if (bar != null) addView(bar, linear())
        if (scroller != null) {
            addView(scroller, linear(height = 0, weight = 1f))
            if (bar != null) scroller.setOnScrollChangeListener { _, _, y, _, _ -> bar.lift(y > 0) }
        } else {
            addView(column, linear(WRAP_CONTENT, 0, weight = 1f, gravity = Gravity.CENTER_HORIZONTAL))
        }
        addView(actions, linear(WRAP_CONTENT, WRAP_CONTENT, gravity = Gravity.CENTER_HORIZONTAL))
        onBars {
            bars = it
            requestLayout()
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val top = if (bar == null) bars.top else 0
        if (paddingTop != top) setPadding(0, top, 0, 0)
        val bottom = if (actions.visibility == VISIBLE) 0 else bars.bottom
        val target = scroller ?: column
        if (target.paddingBottom != bottom) target.setPadding(target.paddingLeft, target.paddingTop, target.paddingRight, bottom)
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }
}

internal fun linear(
    width: Int = MATCH_PARENT,
    height: Int = WRAP_CONTENT,
    weight: Float = 0f,
    gravity: Int = -1,
    start: Int = 0,
    top: Int = 0,
    end: Int = 0,
    bottom: Int = 0,
) = LinearLayout.LayoutParams(width, height, weight).apply {
    this.gravity = gravity
    marginStart = start
    marginEnd = end
    topMargin = top
    bottomMargin = bottom
}
