package vadiole.coma.ui.common

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.SystemClock
import android.text.TextPaint
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import kotlin.math.ceil
import kotlin.math.max

class HoldButton(context: Context, private val colors: Colors, private val idle: CharSequence, private val counting: (Int) -> CharSequence, private val onDone: () -> Unit) :
    View(context) {
    var duration = 3000L

    internal var progress = 0f
        set(value) {
            field = value.coerceIn(0f, 1f)
            invalidate()
        }

    private var label: CharSequence = idle
    private var holding = false
    private var timed = false
    private var done = false
    private var start = 0L
    private var beat = 0L
    private var release: ValueAnimator? = null
    private val shape = Path()
    private val rect = RectF()
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ink = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val frame = Runnable { step() }
    private val drain = Runnable { letGo() }
    private var cancelledAt = 0L
    private var turnedAt = -GRACE

    init {
        isClickable = true
        isFocusable = true
        contentDescription = idle
        ink.typeface = Type.titleMedium.typeface()
        ink.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, Type.titleMedium.size, resources.displayMetrics)
        ink.letterSpacing = Type.titleMedium.tracking / Type.titleMedium.size
        ink.fontFeatureSettings = "tnum"
        ink.textAlign = Paint.Align.CENTER
    }

    fun reset() {
        release?.cancel()
        holding = false
        timed = false
        done = false
        removeCallbacks(frame)
        removeCallbacks(drain)
        label = idle
        progress = 0f
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), dp(HEIGHT))
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        rect.set(0f, 0f, w.toFloat(), h.toFloat())
        shape.rewind()
        shape.addSquircle(rect, h / 2f)
    }

    override fun onDraw(canvas: Canvas) {
        val save = canvas.save()
        canvas.clipPath(shape)
        canvas.drawColor(colors.secondaryContainer)
        val baseline = height / 2f - (ink.descent() + ink.ascent()) / 2f
        ink.color = colors.onSecondaryContainer
        canvas.drawText(label, 0, label.length, width / 2f, baseline, ink)
        if (progress > 0f) {
            val edge = width * progress
            if (layoutDirection == LAYOUT_DIRECTION_RTL) canvas.clipRect(width - edge, 0f, width.toFloat(), height.toFloat()) else canvas.clipRect(0f, 0f, edge, height.toFloat())
            fill.color = colors.primary
            canvas.drawRect(rect, fill)
            ink.color = colors.onPrimary
            canvas.drawText(label, 0, label.length, width / 2f, baseline, ink)
        }
        canvas.restoreToCount(save)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isEnabled || done) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                Haptics.mark(this)
                isPressed = true
                begin()
            }
            MotionEvent.ACTION_UP -> letGo()
            MotionEvent.ACTION_CANCEL -> interrupt()
        }
        return true
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        turnedAt = SystemClock.uptimeMillis()
        if (turnedAt - cancelledAt < GRACE) keep()
    }

    private fun interrupt() {
        isPressed = false
        if (!holding) return
        holding = false
        removeCallbacks(frame)
        cancelledAt = SystemClock.uptimeMillis()
        if (cancelledAt - turnedAt < GRACE) keep() else postDelayed(drain, GRACE)
    }

    private fun keep() {
        removeCallbacks(drain)
        postDelayed(drain, KEEP)
    }

    private fun begin() {
        removeCallbacks(drain)
        release?.cancel()
        holding = true
        start = SystemClock.uptimeMillis() - (progress * duration).toLong()
        beat = (progress * duration).toLong() / BEAT
        step()
    }

    private fun step() {
        if (!holding) return
        val passed = SystemClock.uptimeMillis() - start
        progress = passed / duration.toFloat()
        show(counting(max(1, ceil((duration - passed) / 1000f).toInt())))
        if (passed >= duration) {
            finish()
            return
        }
        if (passed / BEAT > beat) {
            beat = passed / BEAT
            if (!timed) Haptics.tick(this)
        }
        postOnAnimation(frame)
    }

    private fun finish() {
        holding = false
        timed = false
        done = true
        isPressed = false
        Haptics.longPress(this)
        onDone()
    }

    private fun letGo() {
        isPressed = false
        removeCallbacks(drain)
        if (!holding && progress == 0f) return
        if (release?.isRunning == true) return
        holding = false
        timed = false
        removeCallbacks(frame)
        show(idle)
        val from = progress
        release = ValueAnimator.ofFloat(from, 0f).apply {
            duration = RELEASE
            interpolator = Motion.decelerate
            addUpdateListener { progress = it.animatedValue as Float }
            start()
        }
    }

    private fun show(text: CharSequence) {
        if (label == text) return
        label = text
        if (timed || text == idle) contentDescription = text
        invalidate()
    }

    override fun performClick(): Boolean {
        super.performClick()
        if (done) return true
        if (timed) {
            letGo()
        } else if (!holding) {
            timed = true
            accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
            begin()
        }
        return true
    }

    override fun getAccessibilityClassName(): CharSequence = Button::class.java.name

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.text = label
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (holding) step() else if (progress > 0f && !done) keep()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        removeCallbacks(frame)
        removeCallbacks(drain)
        release?.end()
    }

    private companion object {
        const val HEIGHT = 56
        const val BEAT = 150L
        const val RELEASE = 200L
        const val GRACE = 300L
        const val KEEP = 3000L
    }
}
