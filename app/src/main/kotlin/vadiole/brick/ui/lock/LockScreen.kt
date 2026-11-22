package vadiole.brick.ui.lock

import android.annotation.SuppressLint
import android.content.Context
import android.os.SystemClock
import android.view.MotionEvent
import android.widget.Button
import android.widget.ProgressBar
import vadiole.brick.R
import vadiole.brick.session.LockState
import vadiole.brick.session.Pause
import vadiole.brick.session.Presets
import vadiole.brick.ui.common.Page
import vadiole.brick.ui.common.formatCountdown
import vadiole.brick.ui.common.formatEnd
import vadiole.brick.ui.common.formatSpan
import vadiole.brick.ui.common.pauseLine

@SuppressLint("ClickableViewAccessibility")
class LockScreen(context: Context, private val delegate: Delegate) : Page(context) {
    interface Delegate {
        fun onHoldComplete()
        fun onUnlock()
        fun onLockAgain()
        fun onClose()
    }

    private val status = text().apply { accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE }
    private val countdown = text()
    private val subtitle = text()
    private val detail = text()
    private val hold = Button(context)
    private val holdProgress = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
        max = Presets.HOLD_MS.toInt()
    }
    private val unlock = button(R.string.lock_unlock) { delegate.onUnlock() }
    private val lockAgain = button(R.string.lock_again) { delegate.onLockAgain() }
    private val close = button(R.string.lock_close) { delegate.onClose() }
    private var holdStartedAt = 0L
    private var spokenMinutes = -1L
    private val holdTick = object : Runnable {
        override fun run() {
            val elapsed = SystemClock.uptimeMillis() - holdStartedAt
            if (elapsed >= Presets.HOLD_MS) {
                cancelHold()
                delegate.onHoldComplete()
                return
            }
            holdProgress.progress = elapsed.toInt()
            hold.text = context.getString(R.string.lock_hold_running, (Presets.HOLD_MS - elapsed + 999) / 1000)
            postOnAnimation(this)
        }
    }

    init {
        hold.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> startHold()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> cancelHold()
                MotionEvent.ACTION_MOVE -> if (event.x < 0 || event.y < 0 || event.x > view.width || event.y > view.height) cancelHold()
            }
            false
        }
        cancelHold()
        add(status, countdown, subtitle, detail, hold, holdProgress, unlock, lockAgain, close)
    }

    fun render(state: LockState, keyguardLocked: Boolean) {
        val locked = state as? LockState.Locked
        val canHold = locked?.pause is Pause.Available
        if (!canHold) cancelHold()
        hold.visible(canHold)
        holdProgress.visible(canHold)
        detail.visible(locked != null || state is LockState.Reserved)
        unlock.visible(state is LockState.Reserved || (state is LockState.Paused && keyguardLocked))
        lockAgain.visible(state is LockState.Paused)
        close.visible(state !is LockState.Locked && state !is LockState.Reserved && !(state is LockState.Paused && keyguardLocked))
        countdown.visible(state is LockState.Active)
        when (state) {
            LockState.Idle -> {
                status.setText(R.string.lock_status_finished)
                subtitle.text = context.getString(R.string.lock_finished_none)
            }
            is LockState.Finished -> {
                status.setText(R.string.lock_status_finished)
                subtitle.text = context.getString(R.string.lock_finished_at, formatEnd(context, state.endedAt))
            }
            is LockState.Locked -> {
                status.setText(R.string.lock_status_locked)
                setCountdown(state.leftMs)
                subtitle.text = context.getString(R.string.lock_until, formatEnd(context, state.endAt))
                detail.text = pauseLine(context, state.pause)
            }
            is LockState.Reserved -> {
                status.setText(R.string.lock_status_paused)
                setCountdown(state.pauseMs)
                subtitle.text = context.getString(R.string.lock_reserved)
                detail.text = context.getString(R.string.lock_paused_detail, formatEnd(context, state.endAt))
            }
            is LockState.Paused -> {
                status.setText(R.string.lock_status_paused)
                setCountdown(state.pauseLeftMs)
                subtitle.text = if (state.endsLock) {
                    context.getString(R.string.lock_paused_detail, formatEnd(context, state.endAt))
                } else {
                    context.getString(R.string.lock_paused_until, formatEnd(context, state.pauseEndAt))
                }
            }
        }
    }

    override fun onDetachedFromWindow() {
        cancelHold()
        super.onDetachedFromWindow()
    }

    private fun startHold() {
        holdStartedAt = SystemClock.uptimeMillis()
        removeCallbacks(holdTick)
        holdTick.run()
    }

    private fun cancelHold() {
        removeCallbacks(holdTick)
        holdProgress.progress = 0
        hold.text = context.getString(R.string.lock_hold_idle, formatSpan(context, Presets.HOLD_MS))
    }

    private fun setCountdown(ms: Long) {
        countdown.text = formatCountdown(ms)
        val minutes = (ms + 59_999) / 60_000
        if (minutes != spokenMinutes) {
            spokenMinutes = minutes
            countdown.contentDescription = context.getString(R.string.lock_left, formatSpan(context, minutes * 60_000))
        }
    }

    private fun button(res: Int, onClick: () -> Unit) = Button(context).apply {
        setText(res)
        setOnClickListener { onClick() }
    }

    private fun android.view.View.visible(show: Boolean) {
        visibility = if (show) VISIBLE else GONE
    }
}
