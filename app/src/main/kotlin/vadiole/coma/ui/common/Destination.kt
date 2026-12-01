package vadiole.coma.ui.common

import android.annotation.SuppressLint
import android.content.Context
import android.view.MotionEvent
import android.widget.FrameLayout

interface Route {
    val name: String
}

abstract class Destination(context: Context) : FrameLayout(context) {
    lateinit var route: Route

    var isLeaving = false

    var isEntering = false

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (isLeaving) return false
        if (isEntering) return true
        return super.dispatchTouchEvent(ev)
    }

    private var arranged: Boolean? = null

    // https://developer.android.com/develop/ui/compose/layouts/adaptive/use-window-size-classes
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val short = MeasureSpec.getSize(widthMeasureSpec) >= dp(600) && MeasureSpec.getSize(heightMeasureSpec) < dp(480)
        if (arranged != short) {
            arranged = short
            arrange(short)
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        super.onTouchEvent(event)
        return true
    }

    protected open fun arrange(short: Boolean) = Unit

    open fun refresh() = Unit
}

abstract class Screen(context: Context, colors: Colors, title: Int) : Destination(context) {
    init {
        accessibilityPaneTitle = context.getString(title)
        setBackgroundColor(colors.surface)
    }
}
