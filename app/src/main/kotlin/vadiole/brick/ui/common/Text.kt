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

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        squeeze(0)
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        val layout = layout ?: return
        val lines = layout.lineCount
        if (lines < 2 || MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED) return
        val available = measuredWidth - compoundPaddingLeft - compoundPaddingRight
        if (available <= 0 || layout.getLineWidth(lines - 1) >= available * ORPHAN) return
        var total = 0f
        for (i in 0 until lines) total += layout.getLineWidth(i)
        var target = ceil(total / lines).toInt()
        val step = max(1, available / 40)
        while (target < available) {
            squeeze(available - target)
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            if (this.layout.lineCount == lines) return
            target += step
        }
        squeeze(0)
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    private fun squeeze(by: Int) {
        val centred = gravity and Gravity.HORIZONTAL_GRAVITY_MASK == Gravity.CENTER_HORIZONTAL
        squeezeStart = if (centred) by / 2 else 0
        squeezeEnd = by - squeezeStart
    }

    private companion object {
        const val ORPHAN = 0.4f
    }
}
