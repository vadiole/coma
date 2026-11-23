package vadiole.brick.ui.common

import android.animation.Animator
import android.animation.AnimatorSet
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
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.DecelerateInterpolator
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

class PrimaryButton(
    context: Context,
    private val palette: Palette,
    title: CharSequence,
    fill: Int = palette.text,
    ink: Int = palette.background,
) : View(context) {
    var fill: Int = fill
        set(value) {
            if (field == value) return
            if (snapping) {
                field = value
                fromFill = value
                return
            }
            fromFill = currentFill()
            fromInk = currentInk()
            field = value
            recolour()
        }

    var ink: Int = ink
        set(value) {
            if (field == value) return
            fromFill = currentFill()
            fromInk = currentInk()
            field = value
            recolour()
        }

    var guarded = false
    var onHoldStart: (() -> Unit)? = null
    var onHoldSecond: ((Int) -> Unit)? = null
    var onHoldCancel: (() -> Unit)? = null
    var onHoldComplete: (() -> Unit)? = null
    var holdActionLabel: CharSequence? = null
    var holdStateLabel: ((Int) -> CharSequence)? = null
    var holdCancelledLabel: CharSequence? = null

    var holdMs: Long = 0L
        set(value) {
            field = value
            if (value == 0L) resetHold()
        }
    var progressColor: Int = palette.accent
        set(value) {
            field = value
            progressPaint.color = value
            invalidate()
        }

    var animateTitle = true

    var title: CharSequence = title
        set(value) {
            if (field == value) return
            field = value
            if (animateTitle && isLaidOut && isShown && animatorsEnabled) fadeTitle(if (titleAlpha >= TITLE_OUT) titleLayout else leaving)
            titleLayout = null
            requestLayout()
            invalidate()
        }

    private fun fadeTitle(from: StaticLayout?) {
        fading?.cancel()
        leaving = from
        titleAlpha = 0f
        fading = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 180L
            interpolator = null
            addUpdateListener {
                titleAlpha = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    fun continueFrom(other: PrimaryButton) {
        if (!isLaidOut || !isShown || !animatorsEnabled) return
        fromFill = other.currentFill()
        fromInk = other.currentInk()
        if (fromFill != fill || fromInk != ink) recolour()
        if (other.title != title) fadeTitle(layoutFor(other.title, other.titleLayout?.width ?: titleWidth.coerceAtLeast(0)))
        invalidate()
    }

    private var fromFill = fill
    private var fromInk = ink

    private var colourT = 1f
    private var colouring: ValueAnimator? = null

    private fun currentFill() = if (colourT < 1f) blend(fromFill, fill, colourT) else fill

    private fun currentInk() = if (colourT < 1f) blend(fromInk, ink, colourT) else ink

    private fun recolour() {
        colouring?.cancel()
        if (!isLaidOut || !isShown || !animatorsEnabled) {
            colourT = 1f
            invalidate()
            return
        }
        colourT = 0f
        colouring = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 180L
            addUpdateListener {
                colourT = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private var titleAlpha = 1f
    private var leaving: StaticLayout? = null
    private var fading: ValueAnimator? = null

    var trailing: CharSequence? = null
        set(value) {
            if (field == value) return
            val slotChanged = (field == null) != (value == null)
            field = value
            trailingText = value?.toString()
            trailingWidth = trailingText?.let { ceil(trailingPaint.measureText(it)) } ?: 0f
            if (slotChanged) titleLayout = null
            requestLayout()
            invalidate()
        }

    var busy: Boolean = false
        set(value) {
            if (field == value) return
            field = value
            if (value) startTime = SystemClock.uptimeMillis()
            isClickable = !value
            refreshDrawableState()
            if (animatorsEnabled) {
                busySpring.animateTo(if (value) 1f else 0f)
            } else {
                busySpring.snapTo(if (value) 1f else 0f)
                busyProgress = busySpring.value
            }
            invalidate()
        }

    private val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = cappedSp(TEXT_BODY)
        typeface = fontSemibold
    }
    private val trailingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = sp(TEXT_BODY)
        fontFeatureSettings = "tnum"
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val focusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(2f)
    }
    private val focusPath = Path()
    private val focusRect = RectF()
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val rect = RectF()
    private val horizontal = dp(24f)
    private val vertical = dp(16f)
    private val gap = dp(12f)
    private val minHeight = px(56f)
    private val dotRadius = dp(2.5f)
    private val dotStep = dp(9f)
    private val dotsWidth = dotStep * (DOTS - 1) + dotRadius * 2 * DOT_SCALE
    private var trailingText: String? = null
    private var trailingWidth = 0f
    private var titleLayout: StaticLayout? = null
    private var titleWidth = -1
    private var startTime = 0L

    private var scale = 1f
    private val pressSpring = SpringAnimator(
        PRESS_STIFFNESS,
        PRESS_DAMPING,
        minVisibleChange = 0.002f,
        value = 1f,
        onUpdate = {
            scale = it
            invalidate()
        },
    )
    private var busyProgress = 0f
    private val busySpring = SpringAnimator(
        BUSY_STIFFNESS,
        minVisibleChange = 0.004f,
        onUpdate = {
            busyProgress = it
            invalidate()
        },
    )

    private var snapping = false
    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = progressColor }
    private var progress = 0f
    private var holding = false
    private var holdByAccessibility = false
    private var holdStartedAt = 0L
    private var holdSecond = 0
    private var swallow = false
    private var ignoring = false
    private var attachedAt = 0L
    private var releaseAnimation: Animator? = null
    private val holdSlop = dp(16f)
    private val complete = Runnable { finishHold() }
    private val frame = object : Runnable {
        override fun run() {
            if (!holding) return
            val elapsed = SystemClock.uptimeMillis() - holdStartedAt
            progress = (elapsed / holdMs.toFloat()).coerceAtMost(1f)
            val second = ((holdMs - elapsed + 999) / 1000).toInt().coerceAtLeast(1)
            if (second != holdSecond) {
                holdSecond = second
                onHoldSecond?.invoke(second)
                if (holdByAccessibility) stateDescription = holdStateLabel?.invoke(second)
            }
            invalidate()
            postOnAnimation(this)
        }
    }

    init {
        isClickable = true
        isFocusable = true
        defaultFocusHighlightEnabled = false
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        attachedAt = SystemClock.uptimeMillis()
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val action = event.actionMasked
        if (action == MotionEvent.ACTION_DOWN) {
            swallow = false
            ignoring = guarded && event.downTime - attachedAt < ViewConfiguration.getDoubleTapTimeout()
        }
        if (ignoring) return false
        if (swallow) {
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) swallow = false
            return true
        }
        if (holdMs <= 0L) return super.onTouchEvent(event)
        if (!isEnabled) return false
        when (action) {
            MotionEvent.ACTION_DOWN -> {
                startHold(accessibility = false)
            }
            MotionEvent.ACTION_MOVE -> {
                val outside = event.x < -holdSlop || event.y < -holdSlop || event.x > width + holdSlop || event.y > height + holdSlop
                if (holding && outside) releaseHold(nudge = false)
            }
            MotionEvent.ACTION_UP -> if (holding) {
                if (SystemClock.uptimeMillis() - holdStartedAt >= holdMs) finishHold() else releaseHold(nudge = true)
            }
            MotionEvent.ACTION_CANCEL -> if (holding) releaseHold(nudge = false)
        }
        return true
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (holdMs <= 0L || keyCode !in CONFIRM_KEYS || !isEnabled) return super.onKeyDown(keyCode, event)
        if (event.repeatCount == 0 && !holding) startHold(accessibility = false)
        return true
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (holdMs <= 0L || keyCode !in CONFIRM_KEYS) return super.onKeyUp(keyCode, event)
        if (holding && !holdByAccessibility) {
            if (SystemClock.uptimeMillis() - holdStartedAt >= holdMs) finishHold() else releaseHold(nudge = true)
        }
        return true
    }

    private fun startHold(accessibility: Boolean) {
        resetHold()
        holding = true
        holdByAccessibility = accessibility
        holdStartedAt = SystemClock.uptimeMillis()
        holdSecond = 0
        if (!accessibility) {
            isPressed = true
            Haptics.mark(this)
        }
        onHoldStart?.invoke()
        postDelayed(complete, holdMs)
        frame.run()
    }

    private fun finishHold() {
        if (!holding || !isEnabled) return
        val byTouch = !holdByAccessibility
        stopHold()
        Haptics.longPress(this)
        snapping = true
        colouring?.cancel()
        colourT = 1f
        fill = progressColor
        snapping = false
        progress = 0f
        swallow = byTouch
        holdByAccessibility = false
        stateDescription = null
        invalidate()
        onHoldComplete?.invoke()
    }

    private fun releaseHold(nudge: Boolean) {
        val wasAccessibility = holdByAccessibility
        stopHold()
        releaseAnimation?.cancel()
        onHoldCancel?.invoke()
        stateDescription = if (wasAccessibility) holdCancelledLabel else null
        if (!animatorsEnabled) {
            progress = 0f
            invalidate()
            return
        }
        val start = progress
        val peak = if (nudge) maxOf(start, NUDGE) else start
        val retreat = progressAnimator(peak, 0f, DRAIN_MS)
        releaseAnimation = AnimatorSet().apply {
            if (start < peak) playSequentially(progressAnimator(start, peak, NUDGE_MS), retreat) else play(retreat)
            start()
        }
    }

    private fun progressAnimator(from: Float, to: Float, durationMs: Long) = ValueAnimator.ofFloat(from, to).apply {
        duration = durationMs
        interpolator = DecelerateInterpolator(1.8f)
        addUpdateListener {
            progress = it.animatedValue as Float
            invalidate()
        }
    }

    private fun stopHold() {
        holding = false
        holdByAccessibility = false
        isPressed = false
        removeCallbacks(complete)
        removeCallbacks(frame)
    }

    private fun resetHold() {
        val wasHolding = holding
        stopHold()
        releaseAnimation?.cancel()
        releaseAnimation = null
        progress = 0f
        if (wasHolding) onHoldCancel?.invoke()
        invalidate()
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (!hasWindowFocus && holding && !holdByAccessibility) releaseHold(nudge = false)
    }

    override fun onFocusChanged(gainFocus: Boolean, direction: Int, previouslyFocusedRect: Rect?) {
        super.onFocusChanged(gainFocus, direction, previouslyFocusedRect)
        if (!gainFocus && holding && !holdByAccessibility && isInTouchMode.not()) releaseHold(nudge = false)
    }

    override fun performAccessibilityAction(action: Int, arguments: Bundle?): Boolean {
        if (holdMs > 0L && action == AccessibilityNodeInfo.ACTION_CLICK && isEnabled) {
            if (holding) releaseHold(nudge = false) else startHold(accessibility = true)
            return true
        }
        return super.performAccessibilityAction(action, arguments)
    }

    private fun slot() = if (trailing == null && !busy) 0f else max(trailingWidth, dotsWidth)

    private fun centered() = trailing == null

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val reserve = when {
            slot() == 0f -> 0f
            centered() -> 2 * (slot() + gap)
            else -> slot() + gap
        }
        val available = max(0, (width - 2 * horizontal - reserve).toInt())
        if (titleLayout == null || available != titleWidth) {
            titleWidth = available
            titleLayout = layoutFor(title, available)
        }
        val textHeight = max(titleLayout?.height ?: 0, ceil(trailingPaint.fontSpacing).toInt())
        val height = max(minHeight, ceil(textHeight + 2 * vertical).toInt())
        setMeasuredDimension(width, resolveSize(height, heightMeasureSpec))
    }

    private fun layoutFor(text: CharSequence, width: Int): StaticLayout = StaticLayout.Builder.obtain(text, 0, text.length, titlePaint, width)
        .phrased()
        .setAlignment(if (centered()) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL)
        .setIncludePad(false)
        .build()

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        rect.set(0f, 0f, w.toFloat(), h.toFloat())
        path.rewind()
        path.addSquircle(rect, h / 2f)
    }

    override fun drawableStateChanged() {
        super.drawableStateChanged()
        val target = if (isPressed && !busy && isEnabled && holdMs <= 0L) PRESSED_SCALE else 1f
        if (!animatorsEnabled) {
            pressSpring.snapTo(target)
            scale = target
            invalidate()
            return
        }
        if (!pressSpring.isRunning) pressSpring.value = scale
        pressSpring.animateTo(target)
    }

    private var usable = 1f
    private var enabling: ValueAnimator? = null

    private fun setEnabledInternal(enabled: Boolean) {
        if (enabled == isEnabled) return
        super.setEnabled(enabled)
        enabling?.cancel()
        val target = if (enabled) 1f else 0f
        if (isLaidOut && isShown && animatorsEnabled) {
            enabling = ValueAnimator.ofFloat(usable, target).apply {
                duration = 150L
                addUpdateListener {
                    usable = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
        } else {
            usable = target
            invalidate()
        }
    }

    override fun performClick(): Boolean {
        if (busy) return false
        return super.performClick()
    }

    override fun onDraw(canvas: Canvas) {
        val layout = titleLayout ?: return
        val foreground = blend(palette.secondary, currentInk(), usable)
        fillPaint.color = blend(palette.track, currentFill(), usable)
        val save = canvas.save()
        if (scale != 1f) canvas.scale(scale, scale, width / 2f, height / 2f)
        canvas.drawPath(path, fillPaint)
        if (progress > 0f) {
            val clip = canvas.save()
            canvas.clipPath(path)
            val reach = width * progress
            if (isRtl) canvas.drawRect(width - reach, 0f, width.toFloat(), height.toFloat(), progressPaint) else canvas.drawRect(0f, 0f, reach, height.toFloat(), progressPaint)
            canvas.restoreToCount(clip)
        }

        val rtl = isRtl
        val cy = height / 2f
        val slot = slot()
        val start = if (centered() && slot > 0f) horizontal + slot + gap else horizontal
        val titleLeft = if (rtl) width - start - layout.width else start
        val old = leaving
        if (old != null && titleAlpha < 1f) {
            titlePaint.color = withAlpha(foreground, (255 * (1f - titleAlpha / TITLE_OUT).coerceAtLeast(0f)).toInt())
            canvas.save()
            canvas.translate(if (rtl) width - start - old.width else start, cy - old.height / 2f)
            old.draw(canvas)
            canvas.restore()
        } else {
            leaving = null
        }
        titlePaint.color = withAlpha(foreground, (255 * ((titleAlpha - TITLE_OUT) / (1f - TITLE_OUT)).coerceIn(0f, 1f)).toInt())
        canvas.save()
        canvas.translate(titleLeft, cy - layout.height / 2f)
        layout.draw(canvas)
        canvas.restore()

        val slotStart = if (rtl) horizontal else width - horizontal - slot
        val text = trailingText
        val trailingAlpha = (1f - busyProgress).coerceIn(0f, 1f)
        if (text != null && trailingAlpha > 0f) {
            trailingPaint.color = withAlpha(foreground, (TRAILING_ALPHA * trailingAlpha).toInt())
            val x = if (rtl) slotStart else slotStart + slot - trailingWidth
            canvas.drawText(text, x, cy - (trailingPaint.descent() + trailingPaint.ascent()) / 2f, trailingPaint)
        }
        if (busyProgress > 0f) drawDots(canvas, foreground, if (rtl) slotStart else slotStart + slot - dotsWidth, cy)
        if (isFocused && !isInTouchMode) {
            val inset = dp(FOCUS_INSET)
            focusRect.set(inset, inset, width - inset, height - inset)
            focusPath.rewind()
            focusPath.addSquircle(focusRect, focusRect.height() / 2f)
            focusPaint.color = foreground
            canvas.drawPath(focusPath, focusPaint)
        }
        canvas.restoreToCount(save)
    }

    private fun drawDots(canvas: Canvas, color: Int, left: Float, cy: Float) {
        val animate = animatorsEnabled && busy
        val wave = (SystemClock.uptimeMillis() - startTime) % PERIOD * DOTS / PERIOD.toFloat()
        val first = left + dotRadius * DOT_SCALE
        val visible = busyProgress.coerceIn(0f, 1f)
        for (i in 0 until DOTS) {
            val distance = abs(wave - i - 0.5f).let { minOf(it, DOTS - it, 1f) }
            val intensity = if (animate) 1f - distance * distance else 0f
            dotPaint.color = withAlpha(color, (255 * visible * (MIN_ALPHA + (1f - MIN_ALPHA) * intensity)).toInt())
            canvas.drawCircle(first + dotStep * i, cy, dotRadius * (1f + (DOT_SCALE - 1f) * intensity), dotPaint)
        }
        if (animate && isShown) postInvalidateOnAnimation()
    }

    override fun getAccessibilityClassName(): CharSequence = Button::class.java.name

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        val trailing = trailing
        info.text = if (trailing == null) title else TextUtils.concat(title, ", ", trailing)
        if (busy) {
            info.isEnabled = false
            info.isClickable = false
            info.removeAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_CLICK)
        } else if (holdMs > 0L && holdActionLabel != null) {
            info.removeAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_CLICK)
            info.addAction(AccessibilityNodeInfo.AccessibilityAction(AccessibilityNodeInfo.ACTION_CLICK, holdActionLabel))
        }
    }

    override fun setEnabled(enabled: Boolean) {
        if (!enabled) resetHold()
        setEnabledInternal(enabled)
    }

    override fun onDetachedFromWindow() {
        resetHold()
        super.onDetachedFromWindow()
        pressSpring.snapTo(1f)
        scale = 1f
        busySpring.snapTo(if (busy) 1f else 0f)
        busyProgress = busySpring.value
    }

    private companion object {
        const val FOCUS_INSET = 4f
        const val TITLE_OUT = 70f / 180f
        val CONFIRM_KEYS = intArrayOf(KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_SPACE)
        const val PRESSED_SCALE = 0.97f
        const val PRESS_STIFFNESS = 2500f
        const val PRESS_DAMPING = 0.55f
        const val BUSY_STIFFNESS = 500f
        const val TRAILING_ALPHA = 178
        const val DOTS = 3
        const val PERIOD = 600L
        const val MIN_ALPHA = 0.3f
        const val DOT_SCALE = 1.3f
        const val NUDGE = 0.15f
        const val NUDGE_MS = 60L
        const val DRAIN_MS = 180L
    }
}
