package vadiole.brick.ui.common

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.graphics.drawable.RippleDrawable
import android.os.SystemClock
import android.view.Gravity
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.TextView
import kotlin.math.abs

@SuppressLint("AppCompatCustomView")
class TextButton(context: Context, palette: Palette, title: CharSequence, private val ink: Int = palette.text) : TextView(context) {
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dotRadius = dp(2.5f)
    private val dotStep = dp(10f)
    private var busyProgress = 0f
    private var busyFade: ValueAnimator? = null
    private var startTime = 0L

    var busy = false
        set(value) {
            if (field == value) return
            field = value
            if (value) startTime = SystemClock.uptimeMillis()
            busyFade?.cancel()
            val target = if (value) 1f else 0f
            if (!isLaidOut || !animatorsEnabled) {
                showBusy(target)
                return
            }
            busyFade = ValueAnimator.ofFloat(busyProgress, target).apply {
                duration = BUSY_MS
                addUpdateListener { showBusy(it.animatedValue as Float) }
                start()
            }
        }

    init {
        phrased()
        text = title
        textSize = TEXT_CONTROL
        typeface = fontMedium
        setTextColor(ink)
        gravity = Gravity.CENTER
        includeFontPadding = false
        minHeight = px(48f)
        minWidth = px(48f)
        setPaddingRelative(px(16f), px(12f), px(16f), px(12f))
        isClickable = true
        isFocusable = true
        background = RippleDrawable(ColorStateList.valueOf(palette.ripple), null, Mask())
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        fadeEnabled(enabled)
    }

    private fun showBusy(progress: Float) {
        busyProgress = progress
        setTextColor(withAlpha(ink, (255 * (1f - progress)).toInt()))
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (busyProgress <= 0f) return
        val animate = animatorsEnabled && busy
        val wave = (SystemClock.uptimeMillis() - startTime) % PERIOD * DOTS / PERIOD.toFloat()
        val cx = width / 2f
        val cy = height / 2f
        for (i in 0 until DOTS) {
            val distance = abs(wave - i - 0.5f).let { minOf(it, DOTS - it, 1f) }
            val intensity = if (animate) 1f - distance * distance else 0f
            dotPaint.color = withAlpha(ink, (255 * busyProgress * (MIN_ALPHA + (1f - MIN_ALPHA) * intensity)).toInt())
            canvas.drawCircle(cx + (i - 1) * dotStep, cy, dotRadius * (1f + 0.3f * intensity), dotPaint)
        }
        if (animate && isShown) postInvalidateOnAnimation()
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        if (busy) info.isEnabled = false
    }

    override fun getAccessibilityClassName(): CharSequence = Button::class.java.name

    private companion object {
        const val BUSY_MS = 160L
        const val DOTS = 3
        const val PERIOD = 600L
        const val MIN_ALPHA = 0.3f
    }

    private class Mask : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val rect = RectF()
        private val path = Path()

        override fun onBoundsChange(bounds: Rect) {
            rect.set(bounds)
            path.rewind()
            path.addSquircle(rect, rect.height() / 2f)
        }

        override fun draw(canvas: Canvas) {
            canvas.drawPath(path, paint)
        }

        override fun setAlpha(alpha: Int) {
            paint.alpha = alpha
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            paint.colorFilter = colorFilter
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }
}
