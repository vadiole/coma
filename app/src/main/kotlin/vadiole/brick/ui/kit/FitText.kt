package vadiole.brick.ui.kit

import android.content.Context
import android.text.Layout
import android.text.TextPaint
import android.util.TypedValue
import android.view.Gravity
import android.widget.TextView

class FitText(context: Context, private val style: TextStyle, color: Int, private val smallest: Float = 20f) : TextView(context) {
    private val probe = TextPaint()
    private var fitted: CharSequence? = null
    private var fittedWidth = -1

    init {
        style(style)
        setTextColor(color)
        maxLines = 1
        gravity = Gravity.CENTER
        textAlignment = TEXT_ALIGNMENT_CENTER
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val room = MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight
        if (room > 0 && (room != fittedWidth || fitted !== text)) {
            fittedWidth = room
            fitted = text
            val largest = sp(style.size)
            probe.set(paint)
            probe.textSize = largest
            val width = Layout.getDesiredWidth(text, probe)
            val size = if (width > room) (largest * room / width).coerceAtLeast(sp(smallest)) else largest
            if (size != textSize) {
                setTextSize(TypedValue.COMPLEX_UNIT_PX, size)
                lineHeight = (size * style.line / style.size).toInt()
            }
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    private fun sp(value: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, resources.displayMetrics)
}
