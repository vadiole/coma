package vadiole.brick.ui.common

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.RenderEffect
import android.graphics.Shader
import android.view.Gravity
import android.view.View
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.ceil

class SwapText(context: Context, style: TextView.() -> Unit) : FrameLayout(context) {
    private val bleed = ceil(dp(BLUR) * 2f).toInt()
    private val blurs = arrayOfNulls<RenderEffect>(STEPS + 1)
    private val faces = Array(2) { Face(Text(context).apply(style).phrased().apply { setPadding(paddingLeft + bleed, paddingTop + bleed, paddingRight + bleed, paddingBottom + bleed) }) }
    private val probe = Text(context).apply(style).phrased().apply { layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT) }
    private var front = 0
    private var reserveWidth = -1
    private var reserveHeight = 0

    var reserve: List<CharSequence> = emptyList()
        set(value) {
            field = value
            reserveWidth = -1
            requestLayout()
        }

    val text: CharSequence get() = faces[front].view.text

    init {
        clipChildren = false
        clipToPadding = false
        for (face in faces) addView(face.view, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, face.view.gravity and Gravity.VERTICAL_GRAVITY_MASK).apply { setMargins(-bleed, -bleed, -bleed, -bleed) })
        faces[1].show(0f)
        faces[1].view.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun show(next: CharSequence, animate: Boolean) {
        val current = faces[front]
        val other = faces[1 - front]
        if (current.view.text.toString() == next.toString()) {
            current.animate(1f, animate)
            other.animate(0f, animate)
            return
        }
        if (!animate || !isLaidOut || !isShown || !animatorsEnabled) {
            other.animate(0f, false)
            current.view.text = next
            current.animate(1f, false)
            return
        }
        if (other.view.text.toString() != next.toString()) {
            other.cancel()
            other.view.text = next
            other.show(0f)
        }
        front = 1 - front
        current.view.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        other.view.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_AUTO
        current.animate(0f, true)
        other.animate(1f, true)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        if (reserve.isEmpty()) return
        val width = measuredWidth
        if (width != reserveWidth) {
            reserveWidth = width
            reserveHeight = reserve.maxOf(::heightOf)
        }
        if (measuredHeight < reserveHeight) setMeasuredDimension(width, reserveHeight)
    }

    private fun heightOf(text: CharSequence): Int {
        probe.text = text
        probe.measure(MeasureSpec.makeMeasureSpec(reserveWidth, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED))
        return probe.measuredHeight
    }

    private inner class Face(val view: TextView) {
        private var presence = 1f
        private var animator: ValueAnimator? = null

        fun cancel() {
            animator?.cancel()
            animator = null
        }

        fun animate(target: Float, animate: Boolean) {
            if (!animate || !animatorsEnabled) {
                cancel()
                show(target)
                return
            }
            if (presence == target && animator == null) return
            cancel()
            val entering = target > presence
            animator = ValueAnimator.ofFloat(presence, target).apply {
                duration = ((if (entering) ENTER_MS else EXIT_MS) * abs(target - presence)).toLong().coerceAtLeast(1L)
                startDelay = if (entering && presence == 0f) ENTER_DELAY_MS else 0L
                interpolator = if (entering) ENTER else EXIT
                addUpdateListener { show(it.animatedValue as Float) }
                start()
            }
        }

        fun show(value: Float) {
            presence = value
            view.alpha = value
            view.visibility = if (value == 0f) View.GONE else View.VISIBLE
            val scale = 1f - SHRINK * (1f - value)
            view.pivotX = if (isRtl) view.width - view.paddingRight.toFloat() else view.paddingLeft.toFloat()
            view.pivotY = view.height / 2f
            view.scaleX = scale
            view.scaleY = scale
            val step = if (value == 0f) 0 else ((1f - value) * STEPS + 0.5f).toInt()
            view.setRenderEffect(
                if (step == 0) {
                    null
                } else {
                    blurs[step] ?: (dp(BLUR) * step / STEPS).let { RenderEffect.createBlurEffect(it, it, Shader.TileMode.DECAL) }.also { blurs[step] = it }
                },
            )
        }
    }

    private companion object {
        const val ENTER_MS = 260L
        const val EXIT_MS = 140L
        const val ENTER_DELAY_MS = 40L
        const val BLUR = 4f
        const val SHRINK = 0.03f
        const val STEPS = 16
        val ENTER = PathInterpolator(0.32f, 0.72f, 0f, 1f)
        val EXIT = PathInterpolator(0.4f, 0f, 1f, 1f)
    }
}
