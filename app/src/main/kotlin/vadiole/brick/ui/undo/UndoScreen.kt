package vadiole.brick.ui.undo

import android.content.Context
import android.os.SystemClock
import android.widget.Button
import vadiole.brick.R
import vadiole.brick.ui.common.Page

class UndoScreen(context: Context, onCancel: () -> Unit, private val onElapsed: () -> Unit) : Page(context) {
    private val countdown = text().apply { accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE }
    private var endsAt = 0L
    private val tick = object : Runnable {
        override fun run() {
            val left = endsAt - SystemClock.uptimeMillis()
            if (left <= 0) {
                onElapsed()
                return
            }
            countdown.text = context.getString(R.string.undo_countdown, (left + 999) / 1000)
            postDelayed(this, 100L)
        }
    }

    init {
        add(
            countdown,
            Button(context).apply {
                setText(android.R.string.cancel)
                setOnClickListener { onCancel() }
            },
        )
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        endsAt = SystemClock.uptimeMillis() + UNDO_MS
        tick.run()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(tick)
        super.onDetachedFromWindow()
    }

    private companion object {
        const val UNDO_MS = 5_000L
    }
}
