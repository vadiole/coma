package vadiole.coma.ui.common

import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class RoundDrawable(color: Int = Color.WHITE, radius: Float = 0f, private val smooth: Boolean = false) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val rect = RectF()
    private val inner = RectF()
    private val path = Path()
    private val radii = FloatArray(8)
    private val corners = FloatArray(4) { radius }
    private val scaled = FloatArray(4)

    var color: Int
        get() = paint.color
        set(value) {
            if (paint.color == value) return
            paint.color = value
            invalidateSelf()
        }

    var stroke = 0f
        set(value) {
            if (field == value) return
            field = value
            invalidateSelf()
        }

    var strokeColor: Int
        get() = line.color
        set(value) {
            if (line.color == value) return
            line.color = value
            invalidateSelf()
        }

    var top: Float
        get() = corners[0]
        set(value) = corners(value, value, corners[2], corners[3])

    var bottom: Float
        get() = corners[3]
        set(value) = corners(corners[0], corners[1], value, value)

    var radius: Float
        get() = top
        set(value) = corners(value, value, value, value)

    fun corners(topLeft: Float, topRight: Float, bottomRight: Float, bottomLeft: Float) {
        if (corners[0] == topLeft && corners[1] == topRight && corners[2] == bottomRight && corners[3] == bottomLeft) return
        corners[0] = topLeft
        corners[1] = topRight
        corners[2] = bottomRight
        corners[3] = bottomLeft
        invalidateSelf()
    }

    fun sides(start: Float, end: Float, rtl: Boolean) {
        val left = if (rtl) end else start
        val right = if (rtl) start else end
        corners(left, right, right, left)
    }

    var insetX = 0
    var insetY = 0
    var extendBottom = 0

    override fun onBoundsChange(bounds: Rect) {
        rect.set(
            bounds.left + insetX.toFloat(),
            bounds.top + insetY.toFloat(),
            bounds.right - insetX.toFloat(),
            bounds.bottom - insetY.toFloat() + extendBottom,
        )
    }

    private fun squircle(area: RectF, shrink: Float): Path {
        path.rewind()
        for (index in 0..3) scaled[index] = (corners[index] - shrink).coerceAtLeast(0f)
        path.addSquircle(area, scaled)
        return path
    }

    private fun round(area: RectF, shrink: Float): Path {
        val limit = min(area.width(), area.height()) / 2f
        for (index in 0..3) {
            val value = min((corners[index] - shrink).coerceAtLeast(0f), limit)
            radii[index * 2] = value
            radii[index * 2 + 1] = value
        }
        path.rewind()
        path.addRoundRect(area, radii, Path.Direction.CW)
        return path
    }

    private fun shape(area: RectF, shrink: Float) = if (smooth) squircle(area, shrink) else round(area, shrink)

    override fun draw(canvas: Canvas) {
        if (Color.alpha(paint.color) != 0) canvas.drawPath(shape(rect, 0f), paint)
        if (stroke > 0f && Color.alpha(line.color) != 0) {
            line.strokeWidth = stroke
            val half = stroke / 2f
            inner.set(rect.left + half, rect.top + half, rect.right - half, rect.bottom - half - extendBottom)
            canvas.drawPath(shape(inner, half), line)
        }
    }

    override fun getOutline(outline: Outline) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            outline.setPath(shape(rect, 0f))
            return
        }
        val limit = min(rect.width(), rect.height()) / 2f
        outline.setRoundRect(rect.left.toInt(), rect.top.toInt(), rect.right.toInt(), rect.bottom.toInt(), min(corners.min(), limit))
    }

    override fun setAlpha(alpha: Int) = Unit

    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

class Cookie(val points: Int, val depth: Float) {
    companion object {
        val Nine = Cookie(9, 0.07f)
        val Six = Cookie(6, 0.1f)
        val Clover = Cookie(4, 0.14f)
        val Scallop = Cookie(12, 0.05f)
    }
}

class CookieDrawable(color: Int, private val cookie: Cookie = Cookie.Nine) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
    private val path = Path()

    var color: Int
        get() = paint.color
        set(value) {
            if (paint.color == value) return
            paint.color = value
            invalidateSelf()
        }

    var rotation = 0f
        set(value) {
            field = value
            invalidateSelf()
        }

    override fun onBoundsChange(bounds: Rect) {
        val size = min(bounds.width(), bounds.height()) / 2f
        path.rewind()
        for (step in 0 until STEPS) {
            val angle = step.toFloat() / STEPS * 2f * PI.toFloat()
            val reach = size * (1f - cookie.depth + cookie.depth * cos(angle * cookie.points))
            val x = bounds.exactCenterX() + reach * cos(angle)
            val y = bounds.exactCenterY() + reach * sin(angle)
            if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
    }

    override fun draw(canvas: Canvas) {
        if (rotation == 0f) {
            canvas.drawPath(path, paint)
            return
        }
        val save = canvas.save()
        canvas.rotate(rotation, bounds.exactCenterX(), bounds.exactCenterY())
        canvas.drawPath(path, paint)
        canvas.restoreToCount(save)
    }

    override fun setAlpha(alpha: Int) = Unit

    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT

    private companion object {
        const val STEPS = 360
    }
}

// https://m3.material.io/foundations/interaction/states/state-layers
fun ripple(content: Int, shape: Drawable?, mask: Drawable? = null) = RippleDrawable(
    ColorStateList.valueOf(Color.argb(0x1A, Color.red(content), Color.green(content), Color.blue(content))),
    shape,
    mask,
)

fun mixColor(from: Int, to: Int, fraction: Float): Int = Color.argb(
    lerp(Color.alpha(from).toFloat(), Color.alpha(to).toFloat(), fraction).toInt(),
    lerp(Color.red(from).toFloat(), Color.red(to).toFloat(), fraction).toInt(),
    lerp(Color.green(from).toFloat(), Color.green(to).toFloat(), fraction).toInt(),
    lerp(Color.blue(from).toFloat(), Color.blue(to).toFloat(), fraction).toInt(),
)

fun blendColor(from: Int, to: Int, fraction: Float): Int {
    val start = if (Color.alpha(from) == 0) to and 0xFFFFFF else from
    val end = if (Color.alpha(to) == 0) from and 0xFFFFFF else to
    return mixColor(start, end, fraction)
}

fun withAlpha(color: Int, fraction: Float): Int = (color and 0xFFFFFF) or ((fraction * 255).toInt().coerceIn(0, 255) shl 24)
