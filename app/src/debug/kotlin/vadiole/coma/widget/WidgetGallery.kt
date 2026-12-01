package vadiole.coma.widget

import android.app.Activity
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.SizeF
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.RemoteViews
import android.widget.ScrollView
import vadiole.coma.session.EndReason
import vadiole.coma.session.LockPlan
import vadiole.coma.ui.common.Colors
import vadiole.coma.ui.common.edgeToEdge

class WidgetGallery : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val colors = Colors.of(this)
        edgeToEdge(colors)
        val matte = if (intent.hasExtra("matte")) intent.getIntExtra("matte", 0) or 0xFF000000.toInt() else null
        if (matte != null) window.setBackgroundDrawable(ColorDrawable(matte))
        val now = System.currentTimeMillis()
        val status = when (intent.getStringExtra("status")) {
            "locked" -> WidgetStatus.Locked(now + 92 * 60_000L)
            "paused" -> WidgetStatus.Paused(now + 252_000L, false)
            "ending" -> WidgetStatus.Ending(now + 252_000L)
            "early" -> WidgetStatus.Early(now - 30 * 60_000L, EndReason.Stopped)
            else -> null
        }
        val panels = (intent.getStringExtra("panels") ?: "lock,until").split(',')
        val views = WidgetViews(this)
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(40), 0, dp(40))
        }
        val presets = listOf(LockPlan.For(45 * 60_000L), LockPlan.For(90 * 60_000L), LockPlan.For(3 * 60 * 60_000L), LockPlan.Until(7 * 60))
        for (panel in panels) {
            val items: List<Triple<Int, Int, (SizeF) -> RemoteViews>> = when (panel) {
                "lock" -> listOf(cell(0, 0, 1, 1) { views.lock(it, null, status) }, cell(1, 0, 2, 1) { views.lock(it, null, status) }, cell(0, 1, 2, 2) { views.lock(it, null, status) }, cell(0, 3, 4, 1) { views.lock(it, null, status) })
                "until" -> listOf(cell(0, 0, 1, 1) { views.lock(it, LockPlan.Until(7 * 60), status) }, cell(1, 0, 2, 1) { views.lock(it, LockPlan.Until(7 * 60), status) }, cell(0, 1, 2, 2) { views.lock(it, LockPlan.Until(7 * 60), status) }, cell(0, 3, 4, 1) { views.lock(it, LockPlan.Until(7 * 60), status) })
                "presets" -> listOf(cell(0, 0, 2, 2) { views.presets(it, WidgetConfig.defaultPresets, status) }, cell(0, 2, 4, 1) { views.presets(it, presets, status) }, cell(0, 3, 4, 2) { views.presets(it, presets, status) })
                else -> listOf(cell(0, 0, 1, 1) { views.total(it) }, cell(2, 0, 2, 1) { views.total(it) }, cell(0, 1, 2, 2) { views.total(it) })
            }
            val rows = items.maxOf { it.first % 100 + it.second % 100 }
            val home = FrameLayout(this).apply {
                background = if (matte != null) null else GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(colors.primaryContainer, colors.secondaryContainer, colors.surfaceContainerHighest)).apply { cornerRadius = dp(28).toFloat() }
            }
            for ((position, span, build) in items) {
                val col = position / 100
                val row = position % 100
                val w = span / 100
                val h = span % 100
                val width = w * CELL_W + (w - 1) * GAP
                val height = h * CELL_H + (h - 1) * GAP
                val frame = FrameLayout(this)
                frame.addView(build(SizeF(width.toFloat(), height.toFloat())).apply(this, frame))
                home.addView(frame, FrameLayout.LayoutParams(dp(width), dp(height)).apply {
                    leftMargin = dp(PAD + col * (CELL_W + GAP))
                    topMargin = dp(PAD + row * (CELL_H + GAP))
                })
            }
            column.addView(home, LinearLayout.LayoutParams(dp(PAD * 2 + 4 * CELL_W + 3 * GAP), dp(PAD * 2 + rows * CELL_H + (rows - 1) * GAP)).apply {
                gravity = android.view.Gravity.CENTER_HORIZONTAL
                bottomMargin = dp(12)
            })
        }
        setContentView(ScrollView(this).apply { addView(column) })
    }

    private fun cell(col: Int, row: Int, w: Int, h: Int, build: (SizeF) -> RemoteViews): Triple<Int, Int, (SizeF) -> RemoteViews> =
        Triple(col * 100 + row, w * 100 + h, build)

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private companion object {
        const val CELL_W = 84
        const val CELL_H = 92
        const val GAP = 8
        const val PAD = 16
    }
}
