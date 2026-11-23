package vadiole.brick.ui.common

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.RadioButton
import android.widget.RadioGroup
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

class SegmentedControl(
    context: Context,
    private val palette: Palette,
    options: List<CharSequence>,
    initial: Int = 0,
    nested: Boolean = false,
) : ViewGroup(context) {
    var onSelected: ((Int) -> Unit)? = null

    var groupTitle: CharSequence? = null

    var selectedIndex: Int
        get() = current
        set(value) = select(value, animate = isLaidOut)

    private val labels = options.toList()
    val count = labels.size
    private var current = 0

    private val baseTextSize = cappedSp(if (nested) TEXT_NESTED else TEXT_CONTROL)
    private val minTextSize = dp(TEXT_SECONDARY).coerceAtMost(baseTextSize)
    private val floorTextSize = dp(TEXT_FLOOR).coerceAtMost(minTextSize)
    private val wholeTextSize = cappedSp(TEXT_NESTED).coerceAtMost(baseTextSize)
    private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = baseTextSize
        typeface = fontMedium
    }
    private val selectedPaint = TextPaint(textPaint).apply { typeface = fontSemibold }
    private val measurePaint = TextPaint(selectedPaint)
    private val layouts = arrayOfNulls<StaticLayout>(count)
    private val selectedLayouts = arrayOfNulls<StaticLayout>(count)
    private var layoutWidth = -1
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.track }
    private val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.text }
    var pillColor: Int
        get() = pillPaint.color
        set(value) {
            pillPaint.color = value
            invalidate()
        }
    var pillInk: Int = palette.background
        set(value) {
            field = value
            invalidate()
        }
    private val focusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(2f)
        color = palette.text
    }
    private val trackPath = Path()
    private val pillPath = Path()
    private val focusPath = Path()
    private val rect = RectF()
    private val inset = dp(3f)
    private val radius: Float get() = (trackBottom - trackTop) / 2f
    private val labelPadding = dp(8f)
    private val tightPadding = dp(4f)
    private val labelVertical = dp(8f)
    private val minTrack = dp(if (nested) 36f else 40f)
    private val minTouch = px(48f)
    private val focusOffset = dp(2f)
    private var segmentWidth = 0f
    private var trackTop = 0f
    private var trackBottom = 0f

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val accessibility = context.getSystemService(AccessibilityManager::class.java)
    private var state = IDLE
    private var activePointerId = MotionEvent.INVALID_POINTER_ID
    private var downX = 0f
    private var downY = 0f
    private var grabOffset = 0f
    private var pressIndex = -1
    private var pressPill = false

    private var pill = 0f
    private val pillSpring = SpringAnimator(
        PILL_STIFFNESS,
        PILL_DAMPING,
        minVisibleChange = 0.001f,
        onUpdate = {
            pill = it
            invalidate()
        },
    )
    private var press = 0f
    private val pressSpring = SpringAnimator(
        PRESS_STIFFNESS,
        PRESS_DAMPING,
        minVisibleChange = 0.002f,
        onUpdate = {
            press = it
            invalidate()
        },
    )

    private val segments = Array(count) { Segment(context, it) }
    private var shade = 1f
    private var fade: ValueAnimator? = null

    init {
        require(count in 2..5) { "SegmentedControl needs 2 to 5 options" }
        require(initial in 0 until count)
        current = initial
        pill = initial.toFloat()
        pillSpring.snapTo(pill)
        setWillNotDraw(false)
        segments.forEach {
            it.id = generateViewId()
            addView(it)
        }
        segments.forEachIndexed { i, segment -> segments.getOrNull(i + 1)?.let { segment.nextFocusForwardId = it.id } }
    }

    override fun addFocusables(views: ArrayList<View>, direction: Int, focusableMode: Int) {
        if (!isEnabled || segments.any { it.isFocused }) return super.addFocusables(views, direction, focusableMode)
        when (direction) {
            FOCUS_FORWARD, FOCUS_DOWN -> segments.first().addFocusables(views, direction, focusableMode)
            FOCUS_BACKWARD, FOCUS_UP -> segments.last().addFocusables(views, direction, focusableMode)
            else -> super.addFocusables(views, direction, focusableMode)
        }
    }

    fun select(index: Int, animate: Boolean) {
        require(index in 0 until count)
        if (index == current) return
        current = index
        notifySegments()
        movePill(animate)
    }

    private fun commit(index: Int) {
        if (index == current) return
        current = index
        notifySegments()
        onSelected?.invoke(index)
    }

    private fun movePill(animate: Boolean) {
        if (animate && animatorsEnabled && isLaidOut) {
            pillSpring.value = pill
            pillSpring.animateTo(current.toFloat())
        } else {
            pillSpring.snapTo(current.toFloat())
            pill = current.toFloat()
            invalidate()
        }
    }

    private fun notifySegments() {
        invalidate()
        if (accessibility?.isEnabled != true) return
        segments.forEach { it.sendAccessibilityEvent(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) }
    }

    private fun animatePress(target: Float) {
        if (animatorsEnabled) {
            pressSpring.animateTo(target)
        } else {
            pressSpring.snapTo(target)
            press = target
            invalidate()
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val horizontal = paddingLeft + paddingRight
        measurePaint.textSize = baseTextSize
        val widest = labels.maxOf { ceil(measurePaint.measureText(it, 0, it.length)) }
        val desired = horizontal + ceil(count * (widest + 2 * (labelPadding + inset))).toInt()
        val width = resolveSize(max(desired, suggestedMinimumWidth), widthMeasureSpec)
        segmentWidth = (width - horizontal).toFloat() / count
        val available = max(0, floor(segmentWidth - 2 * (labelPadding + inset)).toInt())
        if (available != layoutWidth) {
            layoutWidth = available
            val step = sp(0.5f)
            var size = baseTextSize
            while (size - step >= wholeTextSize && widestAt(size) > available) size -= step
            if (widestAt(size) > available) size = baseTextSize
            var room = available
            if (!wordsFit(size, room)) {
                val tight = max(0, floor(segmentWidth - 2 * (tightPadding + inset)).toInt())
                val start = size
                val fit = listOf(available, tight).firstNotNullOfOrNull { width ->
                    generateSequence(start) { (it - step).takeIf { next -> next >= minTextSize } }.firstOrNull { wordsFit(it, width) }?.let { width to it }
                }
                room = fit?.first ?: tight
                size = fit?.second ?: floorTextSize
            }
            textPaint.textSize = size
            selectedPaint.textSize = size
            for (i in 0 until count) {
                layouts[i] = labelLayout(labels[i], textPaint, room)
                selectedLayouts[i] = labelLayout(labels[i], selectedPaint, room)
            }
        }
        val textHeight = (layouts + selectedLayouts).maxOf { it?.height ?: 0 }
        val track = max(minTrack, textHeight + 2 * (labelVertical + inset))
        val content = max(minTouch, ceil(track).toInt())
        val height = resolveSize(content + paddingTop + paddingBottom, heightMeasureSpec)
        val segmentSpec = MeasureSpec.makeMeasureSpec(ceil(segmentWidth).toInt(), MeasureSpec.EXACTLY)
        val heightSpec = MeasureSpec.makeMeasureSpec(height - paddingTop - paddingBottom, MeasureSpec.EXACTLY)
        segments.forEach { it.measure(segmentSpec, heightSpec) }
        setMeasuredDimension(width, height)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val top = paddingTop
        val bottom = height - paddingBottom
        for (i in 0 until count) {
            val center = centerOf(i.toFloat())
            val left = (center - segmentWidth / 2f).roundToInt()
            val right = (center + segmentWidth / 2f).roundToInt()
            segments[i].layout(left, top, right, bottom)
        }
        val track = ceil(max(minTrack, ((layouts + selectedLayouts).maxOf { it?.height ?: 0 }) + 2 * (labelVertical + inset)))
        val centerY = (top + bottom) / 2f
        trackTop = centerY - track / 2f
        trackBottom = centerY + track / 2f
        rect.set(paddingLeft.toFloat(), trackTop, (width - paddingRight).toFloat(), trackBottom)
        trackPath.rewind()
        trackPath.addSquircle(rect, radius)
    }

    private fun centerOf(position: Float): Float =
        if (isRtl) width - paddingRight - (position + 0.5f) * segmentWidth else paddingLeft + (position + 0.5f) * segmentWidth

    private fun positionAt(x: Float): Float =
        (if (isRtl) width - paddingRight - x else x - paddingLeft) / segmentWidth - 0.5f

    private fun indexAt(x: Float): Int = positionAt(x).roundToInt().coerceIn(0, count - 1)

    override fun onDraw(canvas: Canvas) {
        val alpha = (255 * shade).roundToInt()
        trackPaint.alpha = alpha
        pillPaint.alpha = alpha
        canvas.drawPath(trackPath, trackPaint)
        val scale = if (pressPill) 1f - (1f - PRESSED_SCALE) * press else 1f
        val cx = centerOf(pill)
        val cy = (trackTop + trackBottom) / 2f
        val halfWidth = (segmentWidth / 2f - inset) * scale
        val halfHeight = ((trackBottom - trackTop) / 2f - inset) * scale
        rect.set(cx - halfWidth, cy - halfHeight, cx + halfWidth, cy + halfHeight)
        pillPath.rewind()
        pillPath.addSquircle(rect, (radius - inset) * scale)
        canvas.drawPath(pillPath, pillPaint)

        val outside = canvas.save()
        canvas.clipOutPath(pillPath)
        drawLabels(canvas, layouts, palette.text, 0, count - 1)
        canvas.restoreToCount(outside)
        val inside = canvas.save()
        canvas.clipPath(pillPath)
        drawLabels(canvas, selectedLayouts, pillInk, floor(pill).toInt().coerceAtLeast(0), ceil(pill).toInt().coerceAtMost(count - 1))
        canvas.restoreToCount(inside)

        val focused = segments.indexOfFirst { it.isFocused }
        if (focused >= 0) {
            val fx = centerOf(focused.toFloat())
            rect.set(fx - segmentWidth / 2f + inset, trackTop + inset, fx + segmentWidth / 2f - inset, trackBottom - inset)
            rect.inset(-focusOffset, -focusOffset)
            focusPath.rewind()
            focusPath.addSquircle(rect, radius - inset + focusOffset)
            canvas.drawPath(focusPath, focusPaint)
        }
    }

    private fun widestAt(size: Float): Float {
        measurePaint.textSize = size
        return labels.maxOf { measurePaint.measureText(it, 0, it.length) }
    }

    private fun wordsFit(size: Float, width: Int): Boolean {
        measurePaint.textSize = size
        return labels.all { label -> label.split(' ').all { measurePaint.measureText(it) + 1f <= width } }
    }

    private fun labelLayout(text: CharSequence, paint: TextPaint, width: Int): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .phrased()
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(false)
            .setMaxLines(2)
            .build()

    private fun drawLabels(canvas: Canvas, from: Array<StaticLayout?>, color: Int, first: Int, last: Int) {
        val cy = (trackTop + trackBottom) / 2f
        for (i in first..last) {
            val layout = from[i] ?: continue
            val dim = if (!pressPill && i == pressIndex && i != current) 1f - (1f - PRESSED_ALPHA) * press else 1f
            layout.paint.color = withAlpha(color, (255 * dim).roundToInt())
            val save = canvas.save()
            canvas.translate(centerOf(i.toFloat()) - layout.width / 2f, cy - layout.height / 2f)
            layout.draw(canvas)
            canvas.restoreToCount(save)
        }
    }

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean = true

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isEnabled) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                activePointerId = event.getPointerId(0)
                downX = event.x
                downY = event.y
                val position = positionAt(downX)
                pressPill = abs(position - pill) <= 0.5f
                if (pressPill) {
                    state = PENDING_PILL
                    grabOffset = pill - position
                    pressIndex = current
                } else {
                    state = PENDING
                    pressIndex = indexAt(downX)
                }
                animatePress(1f)
            }
            MotionEvent.ACTION_MOVE -> {
                val index = event.findPointerIndex(activePointerId)
                if (index < 0) return true
                val x = event.getX(index)
                val dx = abs(x - downX)
                val dy = abs(event.getY(index) - downY)
                when (state) {
                    PENDING, PENDING_PILL -> {
                        if (dy > touchSlop && dy >= dx) {
                            release()
                        } else if (dx > touchSlop && dx > dy) {
                            parent?.requestDisallowInterceptTouchEvent(true)
                            if (state == PENDING_PILL) {
                                state = DRAGGING
                                pillSpring.cancel()
                                drag(x)
                            } else {
                                state = SLIDING
                                slide(x)
                            }
                        }
                    }
                    DRAGGING -> drag(x)
                    SLIDING -> slide(x)
                }
            }
            MotionEvent.ACTION_POINTER_UP -> {
                if (event.getPointerId(event.actionIndex) == activePointerId) release()
            }
            MotionEvent.ACTION_UP -> {
                if (state == PENDING || state == SLIDING) {
                    val inside = event.y >= 0 && event.y <= height && event.x >= 0 && event.x <= width
                    if (inside) {
                        commit(indexAt(event.x))
                        movePill(animate = true)
                    }
                }
                release()
            }
            MotionEvent.ACTION_CANCEL -> release()
        }
        return true
    }

    private fun drag(x: Float) {
        pill = (positionAt(x) + grabOffset).coerceIn(0f, (count - 1).toFloat())
        invalidate()
    }

    private fun slide(x: Float) {
        val index = indexAt(x)
        if (index == pressIndex) return
        pressIndex = index
        invalidate()
    }

    private fun release() {
        val dragging = state == DRAGGING
        state = IDLE
        activePointerId = MotionEvent.INVALID_POINTER_ID
        animatePress(0f)
        if (dragging) {
            commit(pill.roundToInt())
            movePill(animate = true)
        }
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        segments.forEach { it.isEnabled = enabled }
        fadeParts(enabled)
        if (!enabled && state != IDLE) release()
    }

    private fun fadeParts(enabled: Boolean) {
        val target = if (enabled) 1f else DISABLED_ALPHA
        fade?.cancel()
        if (!isLaidOut || !isShown || !animatorsEnabled) {
            shade = target
            invalidate()
            return
        }
        fade = ValueAnimator.ofFloat(shade, target).apply {
            duration = 180L
            addUpdateListener {
                shade = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun getAccessibilityClassName(): CharSequence = RadioGroup::class.java.name

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.collectionInfo = AccessibilityNodeInfo.CollectionInfo(1, count, false, AccessibilityNodeInfo.CollectionInfo.SELECTION_MODE_SINGLE)
        if (Build.VERSION.SDK_INT >= 34) groupTitle?.let { info.containerTitle = it }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        fade?.cancel()
        shade = if (isEnabled) 1f else DISABLED_ALPHA
        release()
        pressSpring.snapTo(0f)
        press = 0f
        pillSpring.snapTo(current.toFloat())
        pill = current.toFloat()
    }

    private inner class Segment(context: Context, private val index: Int) : View(context) {
        init {
            isClickable = true
            isFocusable = true
            defaultFocusHighlightEnabled = false
            setOnClickListener {
                commit(index)
                movePill(animate = true)
            }
        }

        override fun onFocusChanged(gainFocus: Boolean, direction: Int, previouslyFocusedRect: Rect?) {
            super.onFocusChanged(gainFocus, direction, previouslyFocusedRect)
            this@SegmentedControl.invalidate()
        }

        override fun getAccessibilityClassName(): CharSequence = RadioButton::class.java.name

        override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
            super.onInitializeAccessibilityNodeInfo(info)
            info.text = labels[index]
            info.setCheckedCompat(index == current)
            info.collectionItemInfo = AccessibilityNodeInfo.CollectionItemInfo(0, 1, index, 1, false, index == current)
        }
    }

    private companion object {
        const val IDLE = 0
        const val PENDING = 1
        const val PENDING_PILL = 2
        const val DRAGGING = 3
        const val SLIDING = 4
        const val PRESSED_SCALE = 0.95f
        const val PRESSED_ALPHA = 0.5f
        const val TEXT_NESTED = 14f
        const val TEXT_FLOOR = 12f
        const val PILL_STIFFNESS = 600f
        const val PILL_DAMPING = 0.8f
        const val PRESS_STIFFNESS = 600f
        const val PRESS_DAMPING = 0.6f
    }
}
