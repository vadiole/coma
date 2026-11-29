package vadiole.brick.ui.lock

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.text.TextPaint
import android.view.Choreographer
import android.view.View
import android.widget.TextView
import vadiole.brick.ui.kit.Colors
import vadiole.brick.ui.kit.Motion
import vadiole.brick.ui.kit.SpringAnimator
import vadiole.brick.ui.kit.Type
import vadiole.brick.ui.kit.animatorDurationScale
import vadiole.brick.ui.kit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class KeptShape(context: Context, colors: Colors) : View(context), Choreographer.FrameCallback {
    var onSettled: () -> Unit = {}

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors.primaryContainer }
    private val ink = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colors.onPrimaryContainer
        typeface = Type.hero.typeface()
        fontFeatureSettings = "tnum"
    }
    private val path = Path()
    private val bounds = Rect()
    private val runs = ArrayList<Pair<String, Float>>()
    private var textSize = 0f
    private var textWidth = 0f

    private var grow = 1f
    private var turn = 0f
    private var depth = DEPTH
    private var drift = 0f
    private var shapeAlpha = 1f
    private var numberAlpha = 1f
    private var numberShift = 0f

    private val growSpring = Motion.spatialDefault.animator(0.001f, 1f) { grow = it; invalidate() }
    private val turnSpring = Motion.spatialDefault.animator(0.05f) { turn = it; invalidate() }
    private val shiftSpring = Motion.spatialDefault.animator(0.5f) { numberShift = it; invalidate() }
    private val depthSpring = SpringAnimator(LOBE_STIFFNESS, LOBE_DAMPING, 0.002f, DEPTH, { depth = it; invalidate() }) { canceled ->
        if (!canceled) onSettled()
    }
    private var shapeFade: ValueAnimator? = null
    private var numberFade: ValueAnimator? = null
    private val lobes = Runnable { depthSpring.animateTo(DEPTH) }
    private val number = Runnable {
        numberFade = fade { numberAlpha = it }
        shiftSpring.value = dp(RISE)
        shiftSpring.animateTo(0f)
    }

    private var drifting = false
    private var lastFrame = 0L

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
    }

    fun setText(text: String) {
        runs.clear()
        val clean = text.filter { it != '⁦' && it != '⁩' }
        var at = 0
        while (at < clean.length) {
            val digit = clean[at].isDigit()
            var end = at
            while (end < clean.length && clean[end].isDigit() == digit) end++
            val run = clean.substring(at, end)
            if (digit) {
                runs += run to 1f
            } else {
                val word = run.trim()
                if (word.isEmpty()) {
                    runs += " " to 1f
                } else {
                    if (run.first().isWhitespace() && runs.isNotEmpty()) runs += " " to UNIT * UNIT_GAP
                    runs += word to UNIT
                    if (run.last().isWhitespace()) runs += " " to 1f
                }
            }
            at = end
        }
        textSize = 0f
        requestLayout()
        invalidate()
    }

    fun prepare() {
        cancelAll()
        grow = START_SCALE
        turn = START_TURN
        depth = 0f
        shapeAlpha = 0f
        numberAlpha = 0f
        numberShift = dp(RISE)
        growSpring.snapTo(grow)
        turnSpring.snapTo(turn)
        depthSpring.snapTo(0f)
        invalidate()
    }

    fun play() {
        shapeFade = fade(SHAPE_FADE_MS) { shapeAlpha = it }
        growSpring.animateTo(1f)
        turnSpring.animateTo(0f)
        postDelayed(lobes, scaled(LOBES_AT_MS))
        postDelayed(number, scaled(NUMBER_AT_MS))
        if (animatorDurationScale <= 0f) {
            removeCallbacks(lobes)
            depthSpring.snapTo(DEPTH)
            depth = DEPTH
            onSettled()
        }
    }

    fun settle() {
        cancelAll()
        grow = 1f
        turn = 0f
        depth = DEPTH
        shapeAlpha = 1f
        numberAlpha = 1f
        numberShift = 0f
        growSpring.snapTo(1f)
        turnSpring.snapTo(0f)
        depthSpring.snapTo(DEPTH)
        shiftSpring.snapTo(0f)
        invalidate()
    }

    var idle: Boolean
        get() = drifting
        set(value) {
            if (drifting == value) return
            drifting = value
            lastFrame = 0L
            if (value) Choreographer.getInstance().postFrameCallback(this) else Choreographer.getInstance().removeFrameCallback(this)
        }

    var angle: Float
        get() = drift
        set(value) {
            drift = value
            invalidate()
        }

    override fun doFrame(frameTimeNanos: Long) {
        if (!drifting) return
        val scale = animatorDurationScale
        if (lastFrame != 0L && scale > 0f) {
            drift = (drift + (frameTimeNanos - lastFrame) / 1e9f * DRIFT_PER_SECOND / scale) % 360f
            invalidate()
        }
        lastFrame = frameTimeNanos
        if (scale > 0f) Choreographer.getInstance().postFrameCallback(this) else drifting = false
    }

    private fun cancelAll() {
        removeCallbacks(lobes)
        removeCallbacks(number)
        shapeFade?.cancel()
        numberFade?.cancel()
        growSpring.cancel()
        turnSpring.cancel()
        depthSpring.cancel()
        shiftSpring.cancel()
    }

    private fun fade(duration: Long = NUMBER_FADE_MS, apply: (Float) -> Unit) = ValueAnimator.ofFloat(0f, 1f).apply {
        this.duration = duration
        interpolator = Motion.fade
        addUpdateListener {
            apply(it.animatedValue as Float)
            invalidate()
        }
        start()
    }

    private fun scaled(ms: Long) = (ms * animatorDurationScale).toLong()

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val most = dp(SIZE)
        val width = if (MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED) most else min(most, MeasureSpec.getSize(widthMeasureSpec))
        val height = if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.UNSPECIFIED) most else min(most, MeasureSpec.getSize(heightMeasureSpec))
        val side = min(width, height)
        setMeasuredDimension(side, side)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        textSize = 0f
    }

    private fun fit() {
        if (textSize > 0f || width == 0) return
        val ratio = width / dp(SIZE.toFloat())
        val room = width * INNER / SIZE
        val largest = dp(MAX_TEXT) * ratio
        val wide = measure(largest)
        textSize = if (wide <= room) largest else (largest * room / wide).coerceAtLeast(dp(MIN_TEXT) * ratio)
        textWidth = measure(textSize)
    }

    private fun measure(size: Float): Float {
        var total = 0f
        for ((run, scale) in runs) {
            style(size, scale)
            total += ink.measureText(run)
        }
        return total
    }

    private fun style(size: Float, scale: Float) {
        ink.textSize = size * scale
        ink.letterSpacing = if (scale < 1f) 0f else TRACKING
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val radius = width / 2f
        if (shapeAlpha > 0f) {
            path.rewind()
            for (step in 0 until STEPS) {
                val a = step.toFloat() / STEPS * 2f * PI.toFloat()
                val reach = radius * (1f - depth + depth * cos(a * POINTS))
                if (step == 0) path.moveTo(reach * cos(a), reach * sin(a)) else path.lineTo(reach * cos(a), reach * sin(a))
            }
            path.close()
            val save = canvas.save()
            canvas.translate(cx, cy)
            canvas.rotate(turn + drift)
            canvas.scale(grow, grow)
            fill.alpha = (shapeAlpha * 255).toInt()
            canvas.drawPath(path, fill)
            canvas.restoreToCount(save)
        }
        if (numberAlpha <= 0f || runs.isEmpty()) return
        fit()
        style(textSize, 1f)
        ink.getTextBounds(DIGIT, 0, 1, bounds)
        val baseline = cy + bounds.height() / 2f + numberShift
        var x = cx - textWidth / 2f
        ink.alpha = (numberAlpha * 255).toInt()
        for ((run, scale) in runs) {
            style(textSize, scale)
            canvas.drawText(run, x, baseline, ink)
            x += ink.measureText(run)
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        idle = false
        if (numberAlpha > 0f || shapeAlpha > 0f) settle()
    }

    override fun getAccessibilityClassName(): CharSequence = TextView::class.java.name

    private companion object {
        const val SIZE = 296
        const val INNER = 216
        const val MAX_TEXT = 88f
        const val MIN_TEXT = 28f
        const val UNIT = 0.45f
        const val UNIT_GAP = 0.3f
        const val TRACKING = -0.02f
        const val POINTS = 9
        const val STEPS = 180
        const val DEPTH = 0.075f
        const val START_SCALE = 0.32f
        const val START_TURN = -72f
        const val LOBE_STIFFNESS = 240f
        const val LOBE_DAMPING = 0.42f
        const val LOBES_AT_MS = 140L
        const val NUMBER_AT_MS = 120L
        const val SHAPE_FADE_MS = 120L
        const val NUMBER_FADE_MS = 200L
        const val RISE = 12f
        const val DRIFT_PER_SECOND = 3f
        const val DIGIT = "8"
    }
}
