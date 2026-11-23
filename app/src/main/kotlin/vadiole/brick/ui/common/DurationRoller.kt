package vadiole.brick.ui.common

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.os.Bundle
import android.os.SystemClock
import android.text.TextPaint
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction
import android.widget.SeekBar
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class DurationRoller(context: Context, palette: Palette) : View(context) {
    var onValueChanged: ((Int) -> Unit)? = null
    var describe: ((Int) -> CharSequence)? = null
    var label: (Int) -> String = { it.toString() }
        set(value) {
            field = value
            labelCache.clear()
            invalidate()
        }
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
    private val margin = dp(24f)
    private val maxColumn = dp(CONTENT_WIDTH)
    private val rowHeight = dp(20f)
    private val minorWidth = dp(1f)
    private val minorHeight = dp(8f)
    private val majorWidth = dp(1.5f)
    private val centreWidth = dp(3f)
    private val centreHeight = dp(32f)
    private val tapReach = dp(24f)
    private val focusHeight = dp(36f)
    private val focusInset = dp(8f)
    private val centreClear = dp(20f)
    private val centreFull = dp(32f)
    private val tickFrom = dp(3f)
    private val tickFull = dp(8f)
    private val labelFrom = dp(38f)
    private val labelFull = dp(46f)

    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.text
        strokeCap = Paint.Cap.ROUND
    }
    private val centrePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.text }
    private val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = cappedSp(TEXT_SECONDARY)
        fontFeatureSettings = "tnum"
        textAlign = Paint.Align.CENTER
        color = palette.secondary
    }
    private val labelColor = palette.secondary
    private val tickColor = palette.text
    private val focusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(2f)
        color = palette.text
    }
    private val labelHeight = ceil(labelPaint.fontMetrics.let { it.descent - it.ascent }).toInt()
    private val labelBaseline = dp(12f) - labelPaint.fontMetrics.ascent
    private val rowCentre = dp(12f) + labelHeight + dp(8f) + rowHeight / 2f
    private val desiredHeight = ceil(dp(12f) + labelHeight + dp(8f) + rowHeight + dp(16f)).toInt()
    private val centreRect = RectF()
    private val focusRect = RectF()
    private val focusPath = Path()
    private val labelCache = HashMap<Int, String>()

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
    private var zoom = 1f
    private var fling: RollerMotion.Fling? = null
    private var shownFrom = 15
    private var settleTarget = 15
    private var settleMark = false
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
        zoom = 1f
        invalidate()
        if (notify) onValueChanged?.invoke(value)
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
    private val minutesPerPixel: Float get() = RollerMotion.MINUTES_PER_DP * zoom / density

    private fun logicalX(x: Float) = if (isRtl) width - x else x

    private fun smooth(x: Float, from: Float, to: Float): Float {
        val t = ((x - from) / (to - from)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun levelOf(minutes: Int): Int {
        for (i in LEVELS.indices.reversed()) if (minutes % LEVELS[i] == 0) return LEVELS[i]
        return LEVELS[0]
    }

    private fun strength(level: Int, scale: Float): Float = if (level < LABEL_LEVEL) 0f else smooth(level / scale, labelFrom, labelFull)

    override fun onDraw(canvas: Canvas) {
        val left = columnLeft
        val right = columnRight
        val cx = centreX
        val halfColumn = (right - left) / 2f
        val fadeStart = halfColumn * (1f - FADE_EDGE)
        val scale = minutesPerPixel
        val lowest = max(DurationSteps.MIN.toFloat(), position - halfColumn * scale)
        val highest = min(DurationSteps.MAX.toFloat(), position + halfColumn * scale)
        val base = LEVELS.firstOrNull { it / scale >= tickFrom } ?: LEVELS.last()
        var minutes = ceil(lowest / base).toInt() * base
        while (minutes <= highest) {
            val x = cx + (minutes - position) / scale
            val edge = fade(abs(x - cx), halfColumn, fadeStart)
            val level = levelOf(minutes)
            val presence = smooth(level / scale, tickFrom, tickFull) * edge
            if (presence > 0.01f) {
                val major = strength(level, scale)
                val px = if (isRtl) width - x else x
                val alpha = (MINOR_ALPHA + (MAJOR_ALPHA - MINOR_ALPHA) * major) * presence
                val stroke = minorWidth + (majorWidth - minorWidth) * major
                val h = minorHeight + (rowHeight - minorHeight) * major
                tickPaint.color = withAlpha(tickColor, (255 * alpha).roundToInt())
                tickPaint.strokeWidth = stroke
                canvas.drawLine(px, rowCentre - h / 2f + stroke / 2f, px, rowCentre + h / 2f - stroke / 2f, tickPaint)
                if (major > 0.01f) {
                    val clear = ((abs(x - cx) - centreClear) / (centreFull - centreClear)).coerceIn(0f, 1f)
                    val labelAlpha = major * edge * (CENTRE_LABEL_ALPHA + (1f - CENTRE_LABEL_ALPHA) * clear)
                    labelPaint.color = withAlpha(labelColor, (255 * labelAlpha).roundToInt())
                    canvas.drawText(labelCache.getOrPut(minutes) { label(minutes) }, px, labelBaseline, labelPaint)
                }
            }
            minutes += base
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

    private fun fade(distance: Float, halfColumn: Float, fadeStart: Float): Float {
        if (distance > halfColumn + 0.5f) return 0f
        if (distance <= fadeStart) return 1f
        val t = ((distance - fadeStart) / (halfColumn - fadeStart)).coerceIn(0f, 1f)
        return 1f - t * t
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
                    fling = null
                    show(RollerMotion.nearest(position), haptic = false)
                    loop()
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
                            settle(RollerMotion.nearest(position))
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
                if (mode == PENDING || mode == DRAGGING) settle(RollerMotion.nearest(position))
            }
        }
        return true
    }

    private fun lift(event: MotionEvent, index: Int) {
        tracker?.addMovement(event)
        when (mode) {
            PENDING -> if (caught || index < 0 || !tap(logicalX(event.getX(index)))) settle(RollerMotion.nearest(position))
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
        show(RollerMotion.nearest(position), haptic = true)
        invalidate()
    }

    private fun pull(from: Float, delta: Float): Float {
        val min = DurationSteps.MIN.toFloat()
        val max = DurationSteps.MAX.toFloat()
        val span = (width / density).coerceAtLeast(1f)
        return when {
            delta > 0f && from + delta > max -> {
                val edge = max(from, max)
                val over = (edge - max) / RollerMotion.MINUTES_PER_DP
                val give = (1f - over / span).coerceAtLeast(0f)
                edge + (delta - (edge - from)) * RUBBER * give * give
            }
            delta < 0f && from + delta < min -> {
                val edge = min(from, min)
                val over = (min - edge) / RollerMotion.MINUTES_PER_DP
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
        if (outside || abs(velocity) < RollerMotion.FLING_MIN) {
            settle(RollerMotion.nearest(position))
            return
        }
        val next = RollerMotion.Fling(position, velocity, zoom)
        if (next.target == value && abs(next.target - position) < 2.5f) {
            settle(next.target)
            return
        }
        if (!animatorsEnabled) {
            land(next.target, haptic = true)
            return
        }
        fling = next
        shownFrom = value
        mode = FLING
        loop()
    }

    private fun settle(target: Int, mark: Boolean = false) {
        fling = null
        settleTarget = DurationSteps.clamp(target)
        settleMark = mark
        if (!animatorsEnabled || (position == settleTarget.toFloat() && zoom == 1f)) {
            land(settleTarget, haptic = false)
            return
        }
        mode = SETTLE
        loop()
    }

    private fun land(target: Int, haptic: Boolean) {
        fling = null
        mode = IDLE
        position = target.toFloat()
        show(target, haptic, force = true)
        if (settleMark) Haptics.mark(this)
        settleMark = false
        invalidate()
        if (zoom != 1f) loop()
    }

    private fun stop() {
        fling = null
        mode = IDLE
        settleMark = false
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
                val fling = fling
                if (fling == null) {
                    mode = IDLE
                } else {
                    fling.advance(dt)
                    position = fling.value
                    zoom = fling.zoom
                    if (fling.finished) {
                        land(fling.target, haptic = true)
                    } else {
                        show(RollerMotion.shown(position, RollerMotion.quantum(fling.speed), fling.direction, shownFrom), haptic = true)
                    }
                }
            }
            SETTLE -> {
                val before = position
                position += (settleTarget - position) * (1f - exp(-dt / SETTLE_S))
                val speed = abs(position - before) / dt / (RollerMotion.MINUTES_PER_DP * zoom)
                relax(RollerMotion.gain(speed), dt)
                if (abs(settleTarget - position) < minutesPerPixel * 0.5f) {
                    land(settleTarget, haptic = false)
                } else {
                    show(RollerMotion.nearest(position), haptic = false)
                }
            }
            else -> relax(1f, dt)
        }
        invalidate()
        if (mode == FLING || mode == SETTLE || zoom != 1f) loop()
    }

    private fun relax(target: Float, dt: Float) {
        zoom += (target - zoom) * (1f - exp(-dt / RollerMotion.ZOOM_S))
        if (target == 1f && zoom < 1.002f) zoom = 1f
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

    private fun tap(x: Float): Boolean {
        val scale = minutesPerPixel
        val cx = centreX
        val halfColumn = (columnRight - columnLeft) / 2f
        if (fade(abs(x - cx), halfColumn, halfColumn * (1f - FADE_EDGE)) < 0.5f) return false
        val at = position + (x - cx) * scale
        for (level in LEVELS) {
            if (strength(level, scale) < 0.5f) continue
            val candidate = (at / level).roundToInt() * level
            if (candidate < DurationSteps.MIN || candidate > DurationSteps.MAX) return false
            if (abs((candidate - at) / scale) > tapReach || candidate == value) return false
            settle(candidate, mark = true)
            return true
        }
        return false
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
            FLING -> fling?.target ?: value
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
        val landed = if (mode == IDLE) value else if (mode == SETTLE || mode == FLING) heading else RollerMotion.nearest(position)
        stop()
        zoom = 1f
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
        const val LABEL_LEVEL = 15
        val LEVELS = intArrayOf(5, 15, 30, 60, 120, 240, 480)
        const val MINOR_ALPHA = 0.22f
        const val MAJOR_ALPHA = 0.7f
        const val CENTRE_LABEL_ALPHA = 0.4f
        const val FADE_EDGE = 0.12f
        const val RUBBER = 0.15f
        const val SETTLE_S = 0.055f
        const val TICK_GAP_MS = 24L
    }
}
