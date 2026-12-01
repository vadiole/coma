package vadiole.coma.ui.common

import android.graphics.Insets
import android.view.View
import android.view.WindowInsets
import kotlin.math.max
import kotlin.math.min

internal fun View.dp(value: Float): Float = context.dp(value)

internal fun View.dp(value: Int): Int = context.dp(value)

private fun WindowInsets.bars(): Insets = getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())

internal fun View.onBars(apply: (Insets) -> Unit) {
    setOnApplyWindowInsetsListener { _, insets ->
        apply(insets.bars())
        insets
    }
    if (isAttachedToWindow) requestApplyInsets()
    addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
        override fun onViewAttachedToWindow(view: View) = view.requestApplyInsets()

        override fun onViewDetachedFromWindow(view: View) = Unit
    })
}

internal fun View.capped(spec: Int, bars: Insets, limit: Int): Int {
    val room = View.MeasureSpec.getSize(spec) - 2 * max(bars.left, bars.right)
    return View.MeasureSpec.makeMeasureSpec(min(room, dp(limit)), View.MeasureSpec.EXACTLY)
}
