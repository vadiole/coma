package vadiole.coma.ui.common

import android.content.Context
import android.graphics.Canvas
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
        val natural = paint.fontMetricsInt.let { it.descent - it.ascent }
        if (natural > lineHeight && MeasureSpec.getMode(heightMeasureSpec) != MeasureSpec.EXACTLY) {
            val box = maxOf(lineHeight + paddingTop + paddingBottom, minimumHeight)
            setMeasuredDimension(measuredWidth, resolveSize(box, heightMeasureSpec))
        }
    }

    override fun onDraw(canvas: Canvas) {
        val natural = paint.fontMetricsInt.let { it.descent - it.ascent }
        val box = height - paddingTop - paddingBottom
        if (natural <= box) {
            super.onDraw(canvas)
            return
        }
        val lineTop = when (gravity and Gravity.VERTICAL_GRAVITY_MASK) {
            Gravity.BOTTOM -> box - lineHeight
            Gravity.CENTER_VERTICAL -> (box - lineHeight) / 2
            else -> 0
        }
        val save = canvas.save()
        canvas.translate(0f, lineTop + (lineHeight - natural) / 2f)
        super.onDraw(canvas)
        canvas.restoreToCount(save)
    }

    private fun sp(value: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, resources.displayMetrics)
}
