package vadiole.coma.ui.common

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction
import android.widget.SeekBar
import android.widget.Scroller
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class DurationRoller(context: Context, colors: Colors) : View(context) {
    var onValueChanged: ((Int) -> Unit)? = null
    var describe: ((Int) -> CharSequence)? = null
    var stopActionLabel: (Int) -> CharSequence = { it.toString() }
    var sideInsetLeft = 0
        set(value) {
            if (field == value) return
            field = value
            invalidate()
        }
    var sideInsetRight = 0
        set(value) {
            if (field == value) return
            field = value
            invalidate()
        }

    var value: Int = 15
        private set

    private val density = resources.displayMetrics.density
    private val margin = dp(20f)
    private val maxColumn = dp(Column.MAX_WIDTH.toFloat())
    private val spacing = dp(16f)
    private val tickWidth = dp(1.5f)
    private val tickHeight = dp(16f)
    private val centreWidth = dp(3f)
    private val centreHeight = dp(32f)
    private val focusHeight = dp(40f)
    private val focusInset = dp(8f)

    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colors.outline
        strokeCap = Paint.Cap.ROUND
        strokeWidth = tickWidth
    }
    private val centrePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors.onSurface }
    private val tickColor = colors.outline
    private val focusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(3f)
        color = colors.secondary
    }
    private val rowCentre = dp(16f) + centreHeight / 2f
    private val desiredHeight = ceil(dp(16f) + centreHeight + dp(16f)).toInt()
    private val centreRect = RectF()
    private val focusRect = RectF()
    private val focusPath = Path()

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val maxVelocity = ViewConfiguration.get(context).scaledMaximumFlingVelocity.toFloat()
    private var tracker: VelocityTracker? = null
    private var pointerId = MotionEvent.INVALID_POINTER_ID
    private var downX = 0f
    private var downY = 0f
    private var lastX = 0f
    private var caught = false

    private var mode = IDLE
    private var position = 15f
    private val scroller = Scroller(context)
    private var flingTarget = 15
    private var settleTarget = 15
    private var lastFrame = 0L
    private var looping = false
    private var lastTick = 0L
    private val frame = Runnable { step() }

    private val exclusion = Rect()
    private val exclusions = listOf(exclusion)
    private val stopActions = DurationSteps.stops.map { generateViewId() to it }

    init {
        isFocusable = true
        defaultFocusHighlightEnabled = false
        contentDescription = null
    }

    fun setValue(minutes: Int, notify: Boolean = false) {
        stop()
        value = DurationSteps.clamp(minutes - minutes % 5)
        position = value.toFloat()
        invalidate()
        if (notify) onValueChanged?.invoke(value)
    }

    fun halt() {
        if (mode == IDLE) return
        stop()
        land(value, haptic = false)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), resolveSize(desiredHeight, heightMeasureSpec))
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        exclusion.set(0, 0, width, height)
        systemGestureExclusionRects = exclusions
    }

    override fun onRtlPropertiesChanged(layoutDirection: Int) {
        super.onRtlPropertiesChanged(layoutDirection)
        invalidate()
    }

    private val columnLeft: Float get() = max(margin + sideInsetLeft, (width - maxColumn) / 2f)
    private val columnRight: Float get() = min(width - margin - sideInsetRight, (width + maxColumn) / 2f)
    private val centreX: Float get() = (columnLeft + columnRight) / 2f
    private val minutesPerPixel: Float get() = MINUTES_PER_DP / density

    private fun logicalX(x: Float) = if (isRtl) width - x else x

    override fun onDraw(canvas: Canvas) {
        val left = columnLeft
        val right = columnRight
        val cx = centreX
        val halfColumn = (right - left) / 2f
        val reach = halfColumn + margin
        val perTick = spacing / 5f
        val first = max(DurationSteps.MIN, ceil((position - halfColumn / perTick) / 5f).toInt() * 5)
        val last = min(DurationSteps.MAX, ((position + halfColumn / perTick) / 5f).toInt() * 5)
        var minutes = first
        while (minutes <= last) {
            val x = cx + (minutes - position) * perTick
            val edge = fade(abs(x - cx), halfColumn, reach)
            if (edge > 0.01f) {
                val px = if (isRtl) width - x else x
                tickPaint.color = withAlpha(tickColor, edge)
                canvas.drawLine(px, rowCentre - tickHeight / 2f + tickWidth / 2f, px, rowCentre + tickHeight / 2f - tickWidth / 2f, tickPaint)
            }
            minutes += 5
        }
        val physicalCx = if (isRtl) width - cx else cx
        centreRect.set(physicalCx - centreWidth / 2f, rowCentre - centreHeight / 2f, physicalCx + centreWidth / 2f, rowCentre + centreHeight / 2f)
        canvas.drawRoundRect(centreRect, centreWidth / 2f, centreWidth / 2f, centrePaint)
        if (isFocused && !isInTouchMode) {
            focusRect.set(left + focusInset, rowCentre - focusHeight / 2f, right - focusInset, rowCentre + focusHeight / 2f)
            focusPath.rewind()
            focusPath.addSquircle(focusRect, focusHeight / 2f)
            canvas.drawPath(focusPath, focusPaint)
        }
    }

    private fun fade(distance: Float, halfColumn: Float, reach: Float): Float {
        if (distance > halfColumn + 0.5f) return 0f
        val width = reach * 2f
        return ((reach - distance - width * FADE_CLEAR) / (width * (FADE_OPAQUE - FADE_CLEAR))).coerceIn(0f, 1f)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isEnabled) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val tracker = tracker ?: VelocityTracker.obtain().also { tracker = it }
                tracker.clear()
                tracker.addMovement(event)
                pointerId = event.getPointerId(0)
                caught = mode == FLING || mode == SETTLE
                if (caught) {
                    scroller.forceFinished(true)
                    removeCallbacks(frame)
                    looping = false
                    show(DurationSteps.nearest(position), haptic = false)
                    invalidate()
                }
                downX = logicalX(event.x)
                downY = event.y
                mode = PENDING
            }
            MotionEvent.ACTION_MOVE -> {
                val index = event.findPointerIndex(pointerId)
                if (index < 0) return true
                val x = logicalX(event.getX(index))
                when (mode) {
                    PENDING -> {
                        val dx = abs(x - downX)
                        val dy = abs(event.getY(index) - downY)
                        if (dx > touchSlop && dx > dy) {
                            mode = DRAGGING
                            parent?.requestDisallowInterceptTouchEvent(true)
                            tracker?.clear()
                            tracker?.addMovement(event)
                            lastX = x
                        } else if (dy > touchSlop && dy >= dx) {
                            settle(DurationSteps.nearest(position))
                        }
                    }
                    DRAGGING -> {
                        tracker?.addMovement(event)
                        drag(x)
                    }
                }
            }
            MotionEvent.ACTION_UP -> lift(event, event.findPointerIndex(pointerId))
            MotionEvent.ACTION_POINTER_UP -> if (event.getPointerId(event.actionIndex) == pointerId) lift(event, event.actionIndex)
            MotionEvent.ACTION_CANCEL -> {
                pointerId = MotionEvent.INVALID_POINTER_ID
                if (mode == PENDING || mode == DRAGGING) settle(DurationSteps.nearest(position))
            }
        }
        return true
    }

    private fun lift(event: MotionEvent, index: Int) {
        tracker?.addMovement(event)
        when (mode) {
            PENDING -> settle(DurationSteps.nearest(position))
            DRAGGING -> {
                if (index >= 0) drag(logicalX(event.getX(index)))
                release()
            }
        }
        pointerId = MotionEvent.INVALID_POINTER_ID
    }

    private fun drag(x: Float) {
        val delta = (lastX - x) * minutesPerPixel
        lastX = x
        position = pull(position, delta)
        show(DurationSteps.nearest(position), haptic = true)
        invalidate()
    }

    private fun pull(from: Float, delta: Float): Float {
        val min = DurationSteps.MIN.toFloat()
        val max = DurationSteps.MAX.toFloat()
        val span = (width / density).coerceAtLeast(1f)
        return when {
            delta > 0f && from + delta > max -> {
                val edge = max(from, max)
                val over = (edge - max) / MINUTES_PER_DP
                val give = (1f - over / span).coerceAtLeast(0f)
                edge + (delta - (edge - from)) * RUBBER * give * give
            }
            delta < 0f && from + delta < min -> {
                val edge = min(from, min)
                val over = (min - edge) / MINUTES_PER_DP
                val give = (1f - over / span).coerceAtLeast(0f)
                edge + (delta - (edge - from)) * RUBBER * give * give
            }
            else -> from + delta
        }
    }

    private fun release() {
        val tracker = tracker
        var velocity = 0f
        if (tracker != null) {
            tracker.computeCurrentVelocity(1000, maxVelocity)
            val vx = tracker.getXVelocity(pointerId)
            velocity = -(if (isRtl) -vx else vx) / density
        }
        val outside = position < DurationSteps.MIN || position > DurationSteps.MAX
        if (outside || abs(velocity) < FLING_MIN) {
            settle(DurationSteps.nearest(position))
            return
        }
        val direction = if (velocity > 0f) 1 else -1
        val start = toPixels(position)
        scroller.fling(start, 0, (velocity * density).roundToInt(), 0, toPixels(DurationSteps.MIN.toFloat()), toPixels(DurationSteps.MAX.toFloat()), 0, 0)
        val target = DurationSteps.landing(toMinutes(scroller.finalX), DurationSteps.flingStep(abs(velocity)), position, direction)
        if (!animatorsEnabled || target == value && abs(target - position) < 2.5f) {
            scroller.forceFinished(true)
            if (animatorsEnabled) settle(target) else land(target, haptic = true)
            return
        }
        scroller.finalX = toPixels(target.toFloat())
        flingTarget = target
        mode = FLING
        loop()
    }

    private fun toPixels(minutes: Float): Int = ((minutes - DurationSteps.MIN) / 5f * spacing).roundToInt()

    private fun toMinutes(pixels: Int): Float = DurationSteps.MIN + pixels / spacing * 5f

    private fun settle(target: Int) {
        settleTarget = DurationSteps.clamp(target)
        if (!animatorsEnabled || position == settleTarget.toFloat()) {
            land(settleTarget, haptic = false)
            return
        }
        mode = SETTLE
        loop()
    }

    private fun land(target: Int, haptic: Boolean) {
        mode = IDLE
        position = target.toFloat()
        show(target, haptic, force = true)
        invalidate()
    }

    private fun stop() {
        mode = IDLE
        scroller.forceFinished(true)
        removeCallbacks(frame)
        looping = false
    }

    private fun loop() {
        if (looping) return
        looping = true
        lastFrame = System.nanoTime()
        postOnAnimation(frame)
    }

    private fun step() {
        looping = false
        val now = System.nanoTime()
        val dt = ((now - lastFrame) / 1e9f).coerceIn(0.001f, 0.05f)
        when (mode) {
            FLING -> {
                if (scroller.computeScrollOffset() && !scroller.isFinished) {
                    position = toMinutes(scroller.currX)
                    show(DurationSteps.nearest(position), haptic = true)
                } else {
                    land(flingTarget, haptic = true)
                }
            }
            SETTLE -> {
                position += (settleTarget - position) * (1f - exp(-dt / SETTLE_S))
                if (abs(settleTarget - position) < minutesPerPixel * 0.5f) {
                    land(settleTarget, haptic = false)
                } else {
                    show(DurationSteps.nearest(position), haptic = false)
                }
            }
        }
        invalidate()
        if (mode == FLING || mode == SETTLE) loop()
    }

    private fun show(next: Int, haptic: Boolean, force: Boolean = false) {
        if (next == value) return
        value = next
        onValueChanged?.invoke(value)
        stateDescription = describe?.invoke(value)
        if (!haptic) return
        val now = SystemClock.uptimeMillis()
        if (force || now - lastTick >= TICK_GAP_MS) {
            lastTick = now
            Haptics.tick(this)
        }
    }

    private fun jumpTo(target: Int): Boolean {
        val next = DurationSteps.clamp(target)
        if (next == value && mode == IDLE) return false
        settle(next)
        return true
    }

    private val heading: Int
        get() = when (mode) {
            SETTLE -> settleTarget
            FLING -> flingTarget
            else -> value
        }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val up = if (isRtl) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
        val down = if (isRtl) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
        val base = heading
        val target = when (keyCode) {
            up -> DurationSteps.accessibleStep(base, 1)
            down -> DurationSteps.accessibleStep(base, -1)
            KeyEvent.KEYCODE_PAGE_UP -> base + 60
            KeyEvent.KEYCODE_PAGE_DOWN -> base - 60
            KeyEvent.KEYCODE_MOVE_HOME -> DurationSteps.MIN
            KeyEvent.KEYCODE_MOVE_END -> DurationSteps.MAX
            else -> return super.onKeyDown(keyCode, event)
        }
        return jumpTo(target) || super.onKeyDown(keyCode, event)
    }

    override fun onFocusChanged(gainFocus: Boolean, direction: Int, previouslyFocusedRect: Rect?) {
        super.onFocusChanged(gainFocus, direction, previouslyFocusedRect)
        invalidate()
    }

    override fun getAccessibilityClassName(): CharSequence = SeekBar::class.java.name

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.rangeInfo = AccessibilityNodeInfo.RangeInfo(
            AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_INT,
            DurationSteps.MIN.toFloat(),
            DurationSteps.MAX.toFloat(),
            value.toFloat(),
        )
        info.stateDescription = describe?.invoke(value)
        if (isEnabled) {
            if (value > DurationSteps.MIN) info.addAction(AccessibilityAction.ACTION_SCROLL_BACKWARD)
            if (value < DurationSteps.MAX) info.addAction(AccessibilityAction.ACTION_SCROLL_FORWARD)
            info.addAction(AccessibilityAction.ACTION_SET_PROGRESS)
            for ((id, stop) in stopActions) info.addAction(AccessibilityAction(id, stopActionLabel(stop)))
        }
    }

    override fun performAccessibilityAction(action: Int, arguments: Bundle?): Boolean {
        if (isEnabled) {
            when (action) {
                AccessibilityNodeInfo.ACTION_SCROLL_FORWARD -> return jumpTo(DurationSteps.accessibleStep(heading, 1))
                AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD -> return jumpTo(DurationSteps.accessibleStep(heading, -1))
                android.R.id.accessibilityActionSetProgress -> if (arguments != null) {
                    return jumpTo(DurationSteps.nearest(arguments.getFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE)))
                }
            }
            stopActions.firstOrNull { it.first == action }?.let { return jumpTo(it.second) }
        }
        return super.performAccessibilityAction(action, arguments)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        val landed = if (mode == IDLE) value else if (mode == SETTLE || mode == FLING) heading else DurationSteps.nearest(position)
        stop()
        position = landed.toFloat()
        show(landed, haptic = false)
        tracker?.recycle()
        tracker = null
    }

    private companion object {
        const val IDLE = 0
        const val PENDING = 1
        const val DRAGGING = 2
        const val FLING = 3
        const val SETTLE = 4
        const val MINUTES_PER_DP = 5f / 16f
        const val FLING_MIN = 250f
        const val FADE_CLEAR = 0.04f
        const val FADE_OPAQUE = 0.2f
        const val RUBBER = 0.15f
        const val SETTLE_S = 0.055f
        const val TICK_GAP_MS = 24L
    }
}

private val View.isRtl: Boolean get() = layoutDirection == View.LAYOUT_DIRECTION_RTL
