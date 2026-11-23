package vadiole.brick.ui.common

import android.animation.ValueAnimator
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
import android.util.Log
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction
import android.widget.SeekBar
import vadiole.brick.BuildConfig
import vadiole.brick.Tuning
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

class DurationRoller(context: Context, palette: Palette) : View(context) {
    var onValueChanged: ((Int) -> Unit)? = null
    var describe: ((Int) -> CharSequence)? = null
    var label: (Int) -> String = { it.toString() }
        set(value) {
            field = value
            labelCache.clear()
            rebuild()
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

    private val spacing = dp(16f)
    private val half = spacing / 2f
    private val margin = dp(24f)
    private val maxColumn = dp(CONTENT_WIDTH)
    private val rowHeight = dp(20f)
    private val minorWidth = dp(1f)
    private val minorHeight = dp(12f)
    private val majorWidth = dp(1.5f)
    private val centreWidth = dp(3f)
    private val centreHeight = dp(32f)
    private val tapReach = dp(24f)
    private val focusHeight = dp(36f)
    private val focusInset = dp(8f)
    private val minLabelGap = dp(48f)
    private val labelPad = dp(16f)
    private val density = resources.displayMetrics.density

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
        color = withAlpha(palette.text, FOCUS_ALPHA)
    }
    private val labelHeight = ceil(labelPaint.fontMetrics.let { it.descent - it.ascent }).toInt()
    private val labelBaseline = dp(12f) - labelPaint.fontMetrics.ascent
    private val rowCentre = dp(12f) + labelHeight + dp(8f) + rowHeight / 2f
    private val desiredHeight = ceil(dp(12f) + labelHeight + dp(8f) + rowHeight + dp(32f)).toInt()
    private val centreRect = RectF()
    private val focusRect = RectF()
    private val focusPath = Path()

    private val centre = MAX_TICKS
    private val tickValues = IntArray(MAX_TICKS * 2 + 1)
    private val tickTiers = arrayOfNulls<Tier>(MAX_TICKS * 2 + 1)
    private val tickLabels = arrayOfNulls<String>(MAX_TICKS * 2 + 1)
    private var firstTick = centre
    private var lastTick = centre
    private val oldLabels = arrayOfNulls<String>(MAX_TICKS * 2 + 1)
    private var oldFirst = centre
    private var oldLast = centre
    private var oldOffset = 0
    private var labelFade = 1f
    private var fading: ValueAnimator? = null
    private val labelCache = HashMap<Int, String>()
    private val widthCache = HashMap<String, Float>()
    private var widestLabel = 0f

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val maxVelocity = ViewConfiguration.get(context).scaledMaximumFlingVelocity.toFloat()
    private var tracker: VelocityTracker? = null
    private var state = IDLE
    private var pointerId = MotionEvent.INVALID_POINTER_ID
    private var downX = 0f
    private var downY = 0f
    private var lastX = 0f
    private var lastMoveTime = 0L
    private var raw = 0f
    private var tier = Tier.Fine
    private var fineLeft = Tuning.ROLLER_FINE_STEPS
    private var lastDirection = 0
    private var lastStepTier = Tier.Fine
    private var speed = 0f
    private var dragStart = 0

    private var path: IntArray? = null
    private var pathTiers: Array<Tier>? = null
    private var pathIndex = 0
    private var pathDirection = 0
    private var pathHaptics = false
    private var pathMark = false
    private val spring = SpringAnimator(
        Tuning.ROLLER_SPRING_STIFFNESS,
        1f,
        minVisibleChange = 0.5f,
        onUpdate = { onSpring(it) },
        onEnd = { canceled -> if (!canceled) finishPath() },
    )

    private val exclusion = Rect()
    private val exclusions = listOf(exclusion)
    private val stopActions = DurationSteps.stops.map { generateViewId() to it }
    private val traceTime = LongArray(TRACE)
    private val traceSpeed = FloatArray(TRACE)
    private val traceTier = IntArray(TRACE)
    private var traceHead = 0
    private val debugPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        isFocusable = true
        defaultFocusHighlightEnabled = false
        contentDescription = null
        rebuild()
    }

    fun setValue(minutes: Int, notify: Boolean = false) {
        spring.cancel()
        clearPath()
        raw = 0f
        value = DurationSteps.clamp(minutes - minutes % 5)
        rebuild()
        if (notify) onValueChanged?.invoke(value)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), resolveSize(desiredHeight, heightMeasureSpec))
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        exclusion.set(0, 0, width, height)
        systemGestureExclusionRects = exclusions
        rebuild()
    }

    override fun onRtlPropertiesChanged(layoutDirection: Int) {
        super.onRtlPropertiesChanged(layoutDirection)
        invalidate()
    }

    private val columnLeft: Float get() = max(margin + sideInsetLeft, (width - maxColumn) / 2f)
    private val columnRight: Float get() = min(width - margin - sideInsetRight, (width + maxColumn) / 2f)
    private val centreX: Float get() = (columnLeft + columnRight) / 2f

    private fun logicalX(x: Float) = if (isRtl) width - x else x

    private fun stepTier(index: Int): Tier = if (index < fineLeft) Tier.Fine else tier

    private fun rebuild() {
        val visible = if (width == 0) MAX_TICKS else min(MAX_TICKS, ceil((columnRight - columnLeft) / 2f / spacing).toInt() + 2)
        tickValues[centre] = value
        tickTiers[centre] = Tier.Fine
        firstTick = centre
        lastTick = centre
        for (direction in intArrayOf(1, -1)) {
            var current = value
            val route = path?.takeIf { pathDirection == direction }
            val routeTiers = pathTiers
            for (n in 1..visible) {
                val next: Int
                val used: Tier
                val step = pathIndex + n
                if (route != null && routeTiers != null && step < route.size) {
                    next = route[step]
                    used = routeTiers[step]
                } else {
                    val base = if (path != null) routeTiers?.lastOrNull() ?: tier else stepTier(n - 1)
                    used = DurationSteps.gate(current, base, direction)
                    next = DurationSteps.land(current, used, direction)
                }
                if (next == current) break
                current = next
                val index = centre + n * direction
                tickValues[index] = next
                tickTiers[index] = used
                if (direction > 0) lastTick = index else firstTick = index
            }
        }
        widestLabel = 0f
        for (i in firstTick..lastTick) {
            val v = tickValues[i]
            val t = tickTiers[i] ?: Tier.Fine
            val labelled = i == centre && DurationSteps.isLabelled(v, Tier.Fine) || i != centre && DurationSteps.isLabelled(v, t)
            tickLabels[i] = if (labelled) labelText(v) else null
            tickLabels[i]?.let { widestLabel = max(widestLabel, widthOf(it)) }
        }
        for (i in firstTick..lastTick) {
            val text = tickLabels[i] ?: continue
            val v = tickValues[i]
            val t = if (i == centre) Tier.Fine else tickTiers[i] ?: Tier.Fine
            val gap = t.labelGrid / t.step * spacing
            val thin = max(widestLabel + labelPad, minLabelGap) > gap
            if (thin && !DurationSteps.isStop(v) && (v / t.labelGrid) % 2 != 0) tickLabels[i] = null
            if (text.isEmpty()) tickLabels[i] = null
        }
        invalidate()
    }

    private fun labelText(minutes: Int): String = labelCache.getOrPut(minutes) { label(minutes) }

    private fun widthOf(text: String): Float = widthCache.getOrPut(text) { labelPaint.measureText(text) }

    private fun setTier(next: Tier) {
        if (next == tier) return
        if (BuildConfig.DEBUG) Log.d(TAG, "tier $tier -> $next at ${speed.roundToInt()} dp/s, value $value")
        snapshotLabels()
        tier = next
        rebuild()
    }

    private fun snapshotLabels() {
        for (i in firstTick..lastTick) oldLabels[i] = tickLabels[i]
        oldFirst = firstTick
        oldLast = lastTick
        oldOffset = 0
        fading?.cancel()
        if (!animatorsEnabled) {
            labelFade = 1f
            return
        }
        labelFade = 0f
        fading = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = LABEL_FADE_MS
            interpolator = null
            addUpdateListener {
                labelFade = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private fun displayShift(): Float {
        if (state != DRAGGING) return raw
        return when {
            raw > 0f && lastTick == centre -> rubber(raw)
            raw < 0f && firstTick == centre -> -rubber(-raw)
            else -> raw
        }
    }

    private fun pull(from: Float, delta: Float): Float {
        val upper = from > 0f && lastTick == centre && delta < 0f
        val lower = from < 0f && firstTick == centre && delta > 0f
        if (!upper && !lower) return from + delta
        val sign = if (upper) 1f else -1f
        val shown = rubber(from * sign) + delta * sign
        return if (shown > 0f) unrubber(shown) * sign else shown * sign
    }

    private fun unrubber(y: Float): Float {
        val d = width.toFloat().coerceAtLeast(1f)
        return y / (Tuning.ROLLER_RUBBER * (1f - y / d).coerceAtLeast(0.001f))
    }

        private fun rubber(x: Float): Float {
        val d = width.toFloat().coerceAtLeast(1f)
        return d * (1f - 1f / (x * Tuning.ROLLER_RUBBER / d + 1f))
    }

    override fun onDraw(canvas: Canvas) {
        val left = columnLeft
        val right = columnRight
        val cx = centreX
        val halfColumn = (right - left) / 2f
        val fadeStart = halfColumn * (1f - FADE_EDGE)
        val shift = displayShift()
        for (i in firstTick..lastTick) {
            val k = i - centre
            val x = cx + k * spacing - shift
            val alpha = fade(abs(x - cx), halfColumn, fadeStart)
            if (alpha <= 0f) continue
            val v = tickValues[i]
            val stop = DurationSteps.isStop(v)
            val t = if (i == centre) Tier.Fine else tickTiers[i] ?: Tier.Fine
            val major = stop || DurationSteps.isLabelled(v, t)
            val tickAlpha = when {
                stop -> STOP_ALPHA
                major -> MAJOR_ALPHA
                else -> MINOR_ALPHA
            }
            val px = if (isRtl) width - x else x
            tickPaint.color = withAlpha(tickColor, (255 * tickAlpha * alpha).roundToInt())
            tickPaint.strokeWidth = if (major) majorWidth else minorWidth
            val h = if (major) rowHeight else minorHeight
            canvas.drawLine(px, rowCentre - h / 2f + tickPaint.strokeWidth / 2f, px, rowCentre + h / 2f - tickPaint.strokeWidth / 2f, tickPaint)
            drawLabel(canvas, tickLabels[i], px, alpha * labelFade)
            if (labelFade < 1f) {
                val old = i + oldOffset
                if (old in oldFirst..oldLast) drawLabel(canvas, oldLabels[old], px, alpha * (1f - labelFade))
            }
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
        if (isShowingLayoutBounds) drawDebug(canvas)
    }

    private fun drawLabel(canvas: Canvas, text: String?, x: Float, alpha: Float) {
        if (text == null || alpha <= 0.01f) return
        labelPaint.color = withAlpha(labelColor, (255 * alpha).roundToInt())
        canvas.drawText(text, x, labelBaseline, labelPaint)
    }

    private fun fade(distance: Float, halfColumn: Float, fadeStart: Float): Float {
        if (distance > halfColumn + 0.5f) return 0f
        if (distance <= fadeStart) return 1f
        val t = ((distance - fadeStart) / (halfColumn - fadeStart)).coerceIn(0f, 1f)
        return 1f - t * t
    }

    private fun drawDebug(canvas: Canvas) {
        val now = SystemClock.uptimeMillis()
        val top = 0f
        val bottom = height.toFloat()
        val scale = (bottom - top) / TRACE_MAX
        debugPaint.style = Paint.Style.STROKE
        debugPaint.strokeWidth = dp(1f)
        val bands = floatArrayOf(Tuning.ROLLER_COARSE_DOWN, Tuning.ROLLER_COARSE_UP, Tuning.ROLLER_FAST_DOWN, Tuning.ROLLER_FAST_UP)
        for (band in bands) {
            debugPaint.color = DEBUG_BAND
            val y = bottom - band * scale
            canvas.drawLine(0f, y, width.toFloat(), y, debugPaint)
        }
        debugPaint.color = DEBUG_FLING
        val flingY = bottom - Tuning.ROLLER_FLING_MIN * scale
        canvas.drawLine(0f, flingY, width / 4f, flingY, debugPaint)
        debugPaint.style = Paint.Style.FILL
        for (n in 0 until TRACE) {
            val i = (traceHead - 1 - n + TRACE) % TRACE
            val age = now - traceTime[i]
            if (traceTime[i] == 0L || age > TRACE_MS) break
            val x = width * (1f - age / TRACE_MS.toFloat())
            val y = bottom - min(traceSpeed[i], TRACE_MAX) * scale
            debugPaint.color = DEBUG_TIERS[traceTier[i]]
            canvas.drawCircle(x, y, dp(2f), debugPaint)
        }
        debugPaint.color = DEBUG_EXCLUSION
        debugPaint.style = Paint.Style.STROKE
        canvas.drawRect(exclusion, debugPaint)
    }

    private fun trace(time: Long) {
        traceTime[traceHead] = time
        traceSpeed[traceHead] = speed
        traceTier[traceHead] = tier.ordinal
        traceHead = (traceHead + 1) % TRACE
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
                if (spring.isRunning) {
                    spring.cancel()
                    clearPath()
                }
                fading?.end()
                downX = logicalX(event.x)
                downY = event.y
                dragStart = value
                lastMoveTime = event.eventTime
                speed = 0f
                fineLeft = Tuning.ROLLER_FINE_STEPS
                lastDirection = 0
                lastStepTier = Tier.Fine
                state = PENDING
                if (tier != Tier.Fine) tier = Tier.Fine
                rebuild()
            }
            MotionEvent.ACTION_MOVE -> {
                val index = event.findPointerIndex(pointerId)
                if (index < 0 || state == IDLE) return true
                if (state == DRAGGING) tracker?.addMovement(event)
                val x = logicalX(event.getX(index))
                when (state) {
                    PENDING -> {
                        val dx = abs(x - downX)
                        val dy = abs(event.getY(index) - downY)
                        if (dx > touchSlop && dx > dy) {
                            state = DRAGGING
                            parent?.requestDisallowInterceptTouchEvent(true)
                            tracker?.clear()
                            tracker?.addMovement(event)
                            lastX = x
                            lastMoveTime = event.eventTime
                            if (BuildConfig.DEBUG) Log.d(TAG, "claimed at $value")
                        } else if (dy > touchSlop && dy >= dx) {
                            state = IDLE
                            settle()
                        }
                    }
                    DRAGGING -> drag(x, event.eventTime)
                }
            }
            MotionEvent.ACTION_UP -> lift(event, event.findPointerIndex(pointerId))
            MotionEvent.ACTION_POINTER_UP -> if (event.getPointerId(event.actionIndex) == pointerId) lift(event, event.actionIndex)
            MotionEvent.ACTION_CANCEL -> {
                if (state == DRAGGING) raw = displayShift()
                val wasActive = state != IDLE
                state = IDLE
                pointerId = MotionEvent.INVALID_POINTER_ID
                if (wasActive) settle()
            }
        }
        return true
    }

    private fun lift(event: MotionEvent, index: Int) {
        tracker?.addMovement(event)
        when (state) {
            PENDING -> if (index < 0 || !tap(logicalX(event.getX(index)))) settle()
            DRAGGING -> {
                if (index >= 0) drag(logicalX(event.getX(index)), event.eventTime)
                release()
            }
        }
        state = IDLE
        pointerId = MotionEvent.INVALID_POINTER_ID
    }

    private fun drag(x: Float, time: Long) {
        if (time - lastMoveTime >= Tuning.ROLLER_REST_MS) {
            fineLeft = Tuning.ROLLER_FINE_STEPS
            if (tier != Tier.Fine) setTier(Tier.Fine) else rebuild()
        }
        lastMoveTime = time
        val tracker = tracker
        if (tracker != null) {
            tracker.computeCurrentVelocity(1000, maxVelocity)
            speed = abs(tracker.getXVelocity(pointerId)) / density
        }
        updateTier()
        trace(time)
        raw = pull(raw, lastX - x)
        lastX = x
        advance()
        invalidate()
    }

    private fun updateTier() {
        val next = when (tier) {
            Tier.Fine -> if (speed > Tuning.ROLLER_COARSE_UP) Tier.Coarse else Tier.Fine
            Tier.Coarse -> when {
                speed > Tuning.ROLLER_FAST_UP -> Tier.Fast
                speed < Tuning.ROLLER_COARSE_DOWN -> Tier.Fine
                else -> Tier.Coarse
            }
            Tier.Fast -> if (speed < Tuning.ROLLER_FAST_DOWN) Tier.Coarse else Tier.Fast
        }
        setTier(next)
    }

    private fun advance() {
        var feedback = NONE
        val start = value
        while (true) {
            val heading = when {
                raw > half -> 1
                raw < -half -> -1
                else -> break
            }
            if (lastDirection != 0 && heading != lastDirection && state == DRAGGING) {
                fineLeft = Tuning.ROLLER_FINE_STEPS
                lastDirection = heading
                if (tier != Tier.Fine) setTier(Tier.Fine) else rebuild()
            }
            val index = when {
                heading > 0 && lastTick > centre -> centre + 1
                heading < 0 && firstTick < centre -> centre - 1
                else -> break
            }
            val direction = index - centre
            val used = tickTiers[index] ?: Tier.Fine
            value = tickValues[index]
            raw -= direction * spacing
            lastDirection = direction
            lastStepTier = used
            oldOffset += direction
            if (fineLeft > 0) fineLeft--
            feedback = max(feedback, feedbackFor(value, used))
            if (BuildConfig.DEBUG) Log.d(TAG, "step $used -> $value at ${speed.roundToInt()} dp/s")
            rebuild()
        }
        if (value != start) {
            onValueChanged?.invoke(value)
            announce()
            perform(feedback)
        }
    }

    private fun feedbackFor(minutes: Int, used: Tier): Int = when {
        DurationSteps.isStop(minutes) -> MARK
        used == Tier.Fine -> TICK
        used == Tier.Coarse && minutes % 60 == 0 -> TICK
        else -> NONE
    }

    private fun perform(feedback: Int) {
        when (feedback) {
            MARK -> Haptics.mark(this)
            TICK -> Haptics.tick(this)
        }
    }

    private fun release() {
        val tracker = tracker
        var velocity = 0f
        if (tracker != null) {
            tracker.computeCurrentVelocity(1000, maxVelocity)
            val vx = tracker.getXVelocity(pointerId)
            velocity = -(if (isRtl) -vx else vx)
        }
        val releaseSpeed = abs(velocity) / density
        val along = velocity * lastDirection > 0
        val flingTier = if (tier == Tier.Fine) Tier.Fine else lastStepTier
        val flings = flingTier != Tier.Fine && lastDirection != 0 && along && releaseSpeed >= Tuning.ROLLER_FLING_MIN
        if (BuildConfig.DEBUG) Log.d(TAG, "release ${releaseSpeed.roundToInt()} dp/s tier $tier last $lastStepTier dir $lastDirection along $along -> ${if (flings) "fling" else "snap"} at $value")
        raw = displayShift()
        if (!flings) {
            settle()
            return
        }
        val direction = lastDirection
        val travel = min(abs(velocity) * Tuning.ROLLER_PROJECTION, width.toFloat())
        val steps = (travel / spacing).roundToInt()
        val projected = if (flingTier == Tier.Coarse) {
            DurationSteps.coarseTarget(value, direction, steps)
        } else {
            DurationSteps.fastTarget(value, direction, steps) ?: DurationSteps.coarseTarget(value, direction, steps)
        }
        val capped = DurationSteps.capped(projected, dragStart, direction)
        val target = if ((capped - value) * direction > 0) capped else DurationSteps.stopAhead(value, direction) ?: value
        if (BuildConfig.DEBUG) Log.d(TAG, "fling $flingTier $steps steps -> $projected, from $dragStart capped to $capped, lands on $target")
        if (target == value) {
            settle()
            return
        }
        val (values, tiers) = DurationSteps.path(value, target, flingTier)
        follow(values, tiers, velocity, haptics = true, mark = false)
    }

    private fun settle() {
        clearPath()
        if (raw == 0f || !animatorsEnabled) {
            raw = 0f
            rest()
            return
        }
        spring.min = -Float.MAX_VALUE
        spring.max = Float.MAX_VALUE
        spring.value = raw
        spring.velocity = 0f
        pathDirection = 0
        spring.animateTo(0f)
    }

    private fun tap(x: Float): Boolean {
        val cx = centreX
        val halfColumn = (columnRight - columnLeft) / 2f
        val fadeStart = halfColumn * (1f - FADE_EDGE)
        var best = -1
        var bestDistance = Float.MAX_VALUE
        for (i in firstTick..lastTick) {
            val tx = cx + (i - centre) * spacing - raw
            if (fade(abs(tx - cx), halfColumn, fadeStart) < 0.5f) continue
            if (tickLabels[i] == null && !DurationSteps.isStop(tickValues[i])) continue
            val distance = abs(tx - x)
            if (distance <= tapReach && distance < bestDistance) {
                best = i
                bestDistance = distance
            }
        }
        if (best < 0 || best == centre) return false
        val direction = if (best > centre) 1 else -1
        val count = abs(best - centre)
        val values = IntArray(count + 1) { tickValues[centre + it * direction] }
        val tiers = Array(count + 1) { tickTiers[centre + it * direction] ?: Tier.Fine }
        if (BuildConfig.DEBUG) Log.d(TAG, "tap -> ${values.last()}")
        follow(values, tiers, 0f, haptics = false, mark = true)
        return true
    }

    private fun follow(values: IntArray, tiers: Array<Tier>, velocity: Float, haptics: Boolean, mark: Boolean) {
        val direction = if (values.last() > values.first()) 1 else -1
        if (!animatorsEnabled) {
            clearPath()
            raw = 0f
            value = values.last()
            rebuild()
            onValueChanged?.invoke(value)
            announce()
            perform(if (mark || DurationSteps.isStop(value)) MARK else if (haptics) TICK else NONE)
            rest()
            return
        }
        path = values
        pathTiers = tiers
        pathIndex = 0
        pathDirection = direction
        pathHaptics = haptics
        pathMark = mark
        rebuild()
        val start = raw * direction
        val end = (values.size - 1) * spacing
        val omega = sqrt(Tuning.ROLLER_SPRING_STIFFNESS)
        val towards = velocity * direction
        spring.min = min(start, 0f) - spacing
        spring.max = end
        spring.value = start
        spring.velocity = towards.coerceIn(0f, omega * (end - start).coerceAtLeast(0f))
        spring.animateTo(end)
    }

    private fun onSpring(position: Float) {
        val route = path
        if (route == null) {
            raw = position
            invalidate()
            return
        }
        val target = (position / spacing).roundToInt().coerceIn(0, route.size - 1)
        var feedback = NONE
        val start = value
        while (pathIndex < target) {
            pathIndex++
            value = route[pathIndex]
            oldOffset += pathDirection
            if (pathHaptics) feedback = max(feedback, feedbackFor(value, pathTiers?.get(pathIndex) ?: tier))
        }
        raw = (position - pathIndex * spacing) * pathDirection
        if (value != start) {
            rebuild()
            onValueChanged?.invoke(value)
            perform(feedback)
        }
        invalidate()
    }

    private fun finishPath() {
        val route = path
        raw = 0f
        if (route != null) {
            val landed = route.last()
            val changed = landed != value
            value = landed
            clearPath()
            rebuild()
            if (changed) onValueChanged?.invoke(value)
            announce()
            if (pathMark) Haptics.mark(this)
            pathMark = false
        }
        rest()
    }

    private fun rest() {
        fineLeft = Tuning.ROLLER_FINE_STEPS
        if (tier != Tier.Fine) setTier(Tier.Fine) else rebuild()
    }

    private fun clearPath() {
        path = null
        pathTiers = null
        pathIndex = 0
        pathDirection = 0
        pathHaptics = false
    }

    private fun jumpTo(target: Int): Boolean {
        val next = DurationSteps.clamp(target)
        if (next == value && !spring.isRunning) return false
        val from = path?.last()?.takeIf { spring.isRunning } ?: value
        spring.cancel()
        clearPath()
        if (from != value) {
            value = from
            raw = 0f
        }
        if (next == value) {
            settle()
            return true
        }
        val (values, tiers) = DurationSteps.path(value, next, Tier.Fast)
        follow(values, tiers, 0f, haptics = false, mark = false)
        if (!animatorsEnabled) return true
        return true
    }

    private fun announce() {
        stateDescription = describe?.invoke(value)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val up = if (isRtl) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
        val down = if (isRtl) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
        val base = path?.last()?.takeIf { spring.isRunning } ?: value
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
                AccessibilityNodeInfo.ACTION_SCROLL_FORWARD -> return jumpTo(DurationSteps.accessibleStep(value, 1))
                AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD -> return jumpTo(DurationSteps.accessibleStep(value, -1))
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
        spring.cancel()
        fading?.end()
        val landed = path?.last()
        clearPath()
        if (landed != null && landed != value) {
            value = landed
            onValueChanged?.invoke(value)
        }
        raw = 0f
        state = IDLE
        tracker?.recycle()
        tracker = null
        rebuild()
    }

    private companion object {
        const val TAG = "DurationRoller"
        const val IDLE = 0
        const val PENDING = 1
        const val DRAGGING = 2
        const val NONE = 0
        const val TICK = 1
        const val MARK = 2
        const val MAX_TICKS = 48
        const val MINOR_ALPHA = 0.3f
        const val MAJOR_ALPHA = 0.6f
        const val STOP_ALPHA = 0.8f
        const val FADE_EDGE = 0.12f
        const val FOCUS_ALPHA = 77
        const val LABEL_FADE_MS = 120L
        const val TRACE = 240
        const val TRACE_MS = 2000L
        const val TRACE_MAX = 3000f
        const val DEBUG_BAND = 0x88FF9500.toInt()
        const val DEBUG_FLING = 0xFFFF3B30.toInt()
        const val DEBUG_EXCLUSION = 0xFF007AFF.toInt()
        val DEBUG_TIERS = intArrayOf(0xFF34C759.toInt(), 0xFF007AFF.toInt(), 0xFFAF52DE.toInt())
    }
}
