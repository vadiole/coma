package vadiole.brick.ui.common

import android.content.Context
import android.view.Gravity
import android.widget.TextView
import kotlin.math.ceil
import kotlin.math.max

open class Text(context: Context) : TextView(context) {
    private var squeezeStart = 0
    private var squeezeEnd = 0

    override fun getCompoundPaddingLeft(): Int = super.getCompoundPaddingLeft() + if (isRtl) squeezeEnd else squeezeStart

    override fun getCompoundPaddingRight(): Int = super.getCompoundPaddingRight() + if (isRtl) squeezeStart else squeezeEnd

    init {
        setGravity(gravity)
    }

    override fun setGravity(gravity: Int) {
        super.setGravity(gravity)
        textAlignment = if (gravity and Gravity.HORIZONTAL_GRAVITY_MASK == Gravity.CENTER_HORIZONTAL) TEXT_ALIGNMENT_GRAVITY else TEXT_ALIGNMENT_VIEW_START
    }

    override fun onTextChanged(text: CharSequence?, start: Int, lengthBefore: Int, lengthAfter: Int) {
        super.onTextChanged(text, start, lengthBefore, lengthAfter)
        requestLayout()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        squeeze(0)
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        val layout = layout ?: return
        val lines = layout.lineCount
        if (lines < 2 || MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED) return
        val available = measuredWidth - compoundPaddingLeft - compoundPaddingRight
        if (available <= 0) return
        if (if (centred) layout.getLineWidth(lines - 1) >= available * ORPHAN else !orphan(layout, lines - 1)) return
        val step = max(1, available / 40)
        if (centred) {
            var total = 0f
            for (i in 0 until lines) total += layout.getLineWidth(i)
            var target = ceil(total / lines).toInt()
            while (target < available) {
                squeeze(available - target)
                super.onMeasure(widthMeasureSpec, heightMeasureSpec)
                if (this.layout.lineCount == lines) return
                target += step
            }
        } else {
            var target = available - step
            while (target > available / 2) {
                squeeze(available - target)
                super.onMeasure(widthMeasureSpec, heightMeasureSpec)
                val next = this.layout
                if (next.lineCount > lines) break
                if (!orphan(next, lines - 1)) return
                target -= step
            }
        }
        squeeze(0)
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    private fun orphan(layout: android.text.Layout, line: Int): Boolean =
        text.subSequence(layout.getLineStart(line), layout.getLineEnd(line)).trim().none { it == ' ' }

    private val centred: Boolean get() = gravity and Gravity.HORIZONTAL_GRAVITY_MASK == Gravity.CENTER_HORIZONTAL

    private fun squeeze(by: Int) {
        squeezeStart = if (centred) by / 2 else 0
        squeezeEnd = by - squeezeStart
    }

    private companion object {
        const val ORPHAN = 0.4f
    }
}
