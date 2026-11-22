package vadiole.brick.ui.common

import android.content.Context
import android.util.TypedValue
import android.view.View
import kotlin.math.abs

fun View.dp(value: Float) = value * resources.displayMetrics.density

fun View.sp(value: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, resources.displayMetrics)

fun pixelsPerMeter(context: Context): Float {
    val metrics = context.resources.displayMetrics
    val nominal = metrics.densityDpi.toFloat()
    val dpi = if (abs(metrics.xdpi - nominal) / nominal < 0.3f) metrics.xdpi else nominal
    return dpi / 0.0254f
}
