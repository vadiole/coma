package vadiole.brick.ui.lock

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.text.TextPaint
import android.util.TypedValue
import android.view.View
import android.widget.TextView
import vadiole.brick.ui.kit.Type
import kotlin.math.floor
import kotlin.math.min

class HeroText(context: Context, color: Int) : View(context) {
    private val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Type.hero.typeface()
        fontFeatureSettings = "tnum"
        letterSpacing = Type.hero.tracking / Type.hero.size
        textAlign = Paint.Align.CENTER
        this.color = color
    }
    private val largest = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, Type.hero.size, resources.displayMetrics)
    private val smallest = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, MIN_SP, resources.displayMetrics)
    private var shown = ""
    private var pattern = ""
    private var fitted = largest
    private val bounds = Rect()

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
    }

    var text: String
        get() = shown
        set(value) {
            val clean = value.filter { it != '⁦' && it != '⁩' }
            if (clean == shown) return
            shown = clean
            val next = clean.map { if (it.isDigit()) '8' else it }.joinToString("")
            if (next != pattern) {
                pattern = next
                refit()
            }
            invalidate()
        }

    val size: Float get() = fitted

    private fun refit() {
        val room = width - paddingLeft - paddingRight
        if (room <= 0) return
        paint.textSize = largest
        val wide = paint.measureText(pattern.ifEmpty { REFERENCE })
        val next = if (wide <= room) largest else floor(largest * room / wide).coerceAtLeast(smallest)
        if (next != fitted) {
            fitted = next
            invalidate()
        }
    }

    fun rowHeight(width: Int): Int {
        paint.textSize = largest
        val wide = paint.measureText(REFERENCE)
        return min(largest, (largest * width / wide).coerceAtLeast(smallest)).toInt()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(width, resolveSize(rowHeight(width), heightMeasureSpec))
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        refit()
    }

    override fun onDraw(canvas: Canvas) {
        if (shown.isEmpty()) return
        paint.textSize = fitted
        paint.getTextBounds(DIGIT, 0, 1, bounds)
        val baseline = height / 2f + bounds.height() / 2f
        canvas.drawText(shown, width / 2f, baseline, paint)
    }

    override fun getAccessibilityClassName(): CharSequence = TextView::class.java.name

    private companion object {
        const val MIN_SP = 40f
        const val REFERENCE = "8:88:88"
        const val DIGIT = "8"
    }
}
