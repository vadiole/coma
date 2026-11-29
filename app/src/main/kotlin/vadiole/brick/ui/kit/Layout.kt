package vadiole.brick.ui.kit

import android.content.Context
import android.graphics.Insets
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import vadiole.brick.R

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

class Split(context: Context, private val lead: View, private val trail: View, private val gap: Int) : android.view.ViewGroup(context) {
    private var stacked = false

    init {
        addView(lead)
        addView(trail)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val inner = width - paddingLeft - paddingRight
        val free = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        val most = MeasureSpec.makeMeasureSpec(inner, MeasureSpec.AT_MOST)
        val shown = trail.visibility != GONE
        if (shown) trail.measure(most, free)
        val trailWidth = if (shown) trail.measuredWidth + gap else 0
        lead.measure(free, free)
        stacked = shown && lead.measuredWidth + trailWidth > inner && trail.measuredWidth > inner / 2
        val room = if (stacked) inner else (inner - trailWidth).coerceAtLeast(0)
        lead.measure(MeasureSpec.makeMeasureSpec(room, MeasureSpec.AT_MOST), free)
        val content = when {
            !shown -> lead.measuredHeight
            stacked -> lead.measuredHeight + gap + trail.measuredHeight
            else -> maxOf(lead.measuredHeight, trail.measuredHeight)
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
            val start = top + (bottom - top - lead.measuredHeight - gap - trail.measuredHeight) / 2
            place(lead, if (rtl) right - lead.measuredWidth else left, start)
            place(trail, if (rtl) left else right - trail.measuredWidth, start + lead.measuredHeight + gap)
        } else {
            place(lead, if (rtl) right - lead.measuredWidth else left, top + (bottom - top - lead.measuredHeight) / 2)
            if (trail.visibility != GONE) {
                place(trail, if (rtl) left else right - trail.measuredWidth, top + (bottom - top - trail.measuredHeight) / 2)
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
