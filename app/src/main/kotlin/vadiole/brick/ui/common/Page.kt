package vadiole.brick.ui.common

import android.content.Context
import android.view.View
import android.view.WindowInsets
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

open class Page(context: Context) : LinearLayout(context) {
    private val gap = context.obtainStyledAttributes(intArrayOf(android.R.attr.listPreferredItemPaddingStart)).run {
        getDimensionPixelSize(0, 0).also { recycle() }
    }

    init {
        orientation = VERTICAL
        setPadding(gap, gap, gap, gap)
    }

    fun add(vararg views: View) = views.forEach {
        addView(it, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            if (childCount > 0) topMargin = gap
        })
    }

    fun text(res: Int = 0) = TextView(context).apply { if (res != 0) setText(res) }

    fun scrolling(): View = ScrollView(context).apply {
        setOnApplyWindowInsetsListener { view, insets ->
            val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        addView(this@Page)
    }
}
