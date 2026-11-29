package vadiole.brick.ui.lock

import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewTreeObserver
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import android.widget.TextView
import vadiole.brick.R
import vadiole.brick.session.LockState
import vadiole.brick.session.Pause
import vadiole.brick.session.Presets
import vadiole.brick.session.Session
import vadiole.brick.ui.common.Copy
import vadiole.brick.ui.common.Palette
import vadiole.brick.ui.common.PrimaryButton
import vadiole.brick.ui.common.Screen
import vadiole.brick.ui.common.SwapText
import vadiole.brick.ui.common.Text
import vadiole.brick.ui.common.TextButton
import vadiole.brick.ui.common.animatorsEnabled
import vadiole.brick.ui.common.balanced
import vadiole.brick.ui.common.capInsets
import vadiole.brick.ui.common.body
import vadiole.brick.ui.common.countdownPattern
import vadiole.brick.ui.common.fitHero
import vadiole.brick.ui.common.formatAt
import vadiole.brick.ui.common.formatCountdown
import vadiole.brick.ui.common.formatEnd
import vadiole.brick.ui.common.hero
import vadiole.brick.ui.common.px
import vadiole.brick.ui.common.secondary
import vadiole.brick.ui.common.spokenDuration
import vadiole.brick.ui.common.title
import vadiole.brick.ui.common.trimToCaps

class LockScreen(context: Context, private val delegate: Delegate) : Screen(context, Palette(night = true), Gravity.CENTER_VERTICAL) {
    interface Delegate {
        fun onHoldComplete()
        fun onUnlock()
        fun onLockAgain()
        fun onClose()
    }

    private enum class Mode { None, Locked, Paused, Finished }

    private val pausedLabel = TextView(context).body(palette, palette.secondary).apply {
        gravity = Gravity.CENTER
        setText(R.string.lock_paused)
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    private val balance = TextView(context).body(palette, palette.secondary).apply {
        setText(R.string.lock_paused)
        visibility = INVISIBLE
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    private val heroText = TextView(context).hero(palette)
    private val subline = SwapText(context) {
        body(palette, palette.secondary)
        gravity = Gravity.CENTER
    }
    private val lockAgain = TextButton(context, palette, context.getString(R.string.lock_again)).apply {
        setOnClickListener { delegate.onLockAgain() }
    }
    private val finishedTitle = Text(context).title(palette).apply { gravity = Gravity.CENTER }
    private val finishedBody = Text(context).body(palette, palette.secondary).balanced().apply {
        gravity = Gravity.CENTER
        setText(R.string.lock_finished_body)
    }
    private val afterLine = Text(context).secondary(palette).balanced().apply {
        gravity = Gravity.CENTER
        visibility = GONE
    }
    private val footnote = SwapText(context) {
        secondary(palette)
        gravity = Gravity.CENTER_HORIZONTAL or Gravity.BOTTOM
    }
    private val control = PrimaryButton(context, palette, "", fill = palette.track, ink = palette.lightInk).apply {
        progressColor = palette.accent
        holdStateLabel = { s -> context.getString(R.string.lock_hold_state, spokenDuration(context, s * 1000L)) }
        holdCancelledLabel = context.getString(R.string.lock_hold_cancelled)
        onHoldSecond = { s -> title = context.getString(R.string.lock_hold_counting, s) }
        onHoldCancel = { title = context.getString(R.string.lock_hold) }
        onHoldComplete = { delegate.onHoldComplete() }
        setOnClickListener { onControl() }
    }
    private val notes = FrameLayout(context).apply {
        addView(footnote, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM))
        addView(lockAgain, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL))
    }
    private val line = Text(context).body(palette, palette.secondary).apply {
        gravity = Gravity.CENTER
        visibility = INVISIBLE
    }
    private val slot = FrameLayout(context).apply {
        minimumHeight = px(56f)
        addView(control, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        addView(line, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
    }

    private var mode = Mode.None
    private var controlAction = ACTION_NONE
    private var fitted = false
    private var fitPending = false
    private var heroSample = ""
    private var spokenMinute = -1L
    private var lineShown = false
    private var announce = false
    private var afterText: String? = null
    private var pendingUpdate: ((Boolean) -> Unit)? = null

    init {
        content.add(pausedLabel)
        content.add(heroText)
        content.add(subline)
        content.add(balance, top = HERO_GAP)
        content.add(finishedTitle)
        content.add(finishedBody, top = 12)
        content.add(afterLine, top = 16)
        bottom.add(notes)
        bottom.add(slot, top = 16)
    }

    fun render(state: LockState, keyguardLocked: Boolean, session: Session?, after: String? = null) {
        val preset = session?.let { Presets.find(it.presetId) }
        if (preset != null && footnote.reserve.isEmpty() && state is LockState.Active) {
            footnote.reserve = Copy.footnotes(context, preset, session.durationMs) + "\n"
        }
        when (state) {
            LockState.Idle -> renderFinished(null, keyguardLocked, after)
            is LockState.Finished -> renderFinished(state, keyguardLocked, after)
            is LockState.Locked -> renderLocked(state, session)
            is LockState.Reserved -> renderPaused(state, keyguardLocked, reserved = true)
            is LockState.Paused -> renderPaused(state, keyguardLocked, reserved = false)
            is LockState.EndingEarly -> renderLocked(LockState.Locked(state.endsEarlyAt, state.waitLeftMs, Pause.NoPauses), session)
        }
        if (pendingUpdate == null) announceMode()
    }

    private fun announceMode() {
        if (!announce) return
        announce = false
        content.accessibilityPaneTitle = if (mode == Mode.Finished) finishedTitle.text else heroText.contentDescription
    }

    private fun fit(leftMs: Long) {
        if (fitted) return
        heroSample = countdownPattern(leftMs)
        if (heroText.width <= 0) {
            if (fitPending) return
            fitPending = true
            heroText.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
                override fun onPreDraw(): Boolean {
                    heroText.viewTreeObserver.removeOnPreDrawListener(this)
                    fitPending = false
                    if (fitted) return true
                    fitNow()
                    return !fitted
                }
            })
            return
        }
        fitNow()
    }

    private fun fitNow() {
        val width = heroText.width
        if (width <= 0) return
        heroText.fitHero(heroSample, width)
        fitted = true
        trimHero()
    }

    private fun renderLocked(state: LockState.Locked, session: Session?) {
        fit(state.leftMs)
        switchMode(Mode.Locked) { swap ->
            setHero(state.leftMs, state.endAt)
            subline.show(context.getString(R.string.lock_until, formatEnd(context, state.endAt)), animate = !swap)
            subline.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        }
        val preset = session?.let { Presets.find(it.presetId) }
        val durationMs = session?.durationMs ?: 0L
        val pause = state.pause
        if (pause is Pause.Available && preset != null) {
            footnote.show(Copy.footnote(context, preset, durationMs, pause), animate = true)
            control.holdActionLabel = context.getString(
                R.string.lock_hold_action,
                spokenDuration(context, pause.pauseMs),
                spokenDuration(context, Presets.HOLD_MS),
            )
            if (controlAction != ACTION_HOLD) {
                controlAction = ACTION_HOLD
                control.holdMs = Presets.HOLD_MS
                control.fill = palette.track
                control.ink = palette.lightInk
                control.title = context.getString(R.string.lock_hold)
            }
            showLine(false)
        } else {
            footnote.show("", animate = true)
            line.text = Copy.unavailable(context, pause, session)
            controlAction = ACTION_NONE
            control.holdMs = 0L
            showLine(true)
        }
    }

    private fun renderPaused(state: LockState.Active, keyguardLocked: Boolean, reserved: Boolean) {
        fit(state.leftMs)
        footnote.show("", animate = true)
        showLine(false)
        switchMode(Mode.Paused) { swap ->
            subline.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_AUTO
            if (state is LockState.Reserved) {
                pausedLabel.setText(R.string.lock_pause_ready)
                heroText.text = formatCountdown(state.pauseMs)
                spokenMinute = -1
                heroText.contentDescription = context.getString(R.string.lock_ready_description, spokenDuration(context, state.pauseMs))
                subline.show(context.getString(R.string.lock_starts_on_unlock), animate = !swap)
                lockAgain.visibility = INVISIBLE
            } else if (state is LockState.Paused) {
                pausedLabel.setText(R.string.lock_paused)
                setPauseHero(state.pauseLeftMs)
                val text = if (state.endsLock) {
                    formatAt(context, state.endAt, R.string.lock_ends_at, R.string.lock_ends_at_tomorrow)
                } else {
                    formatAt(context, state.pauseEndAt, R.string.lock_locks_again, R.string.lock_locks_again_tomorrow)
                }
                subline.show(text, animate = !swap)
                lockAgain.visibility = VISIBLE
            }
        }
        val unlock = reserved || keyguardLocked
        setButton(
            if (unlock) ACTION_UNLOCK else ACTION_CLOSE,
            if (unlock) R.string.lock_unlock else R.string.lock_close,
            accent = unlock,
        )
    }

    private fun renderFinished(state: LockState.Finished?, keyguardLocked: Boolean, after: String?) {
        afterText = after
        footnote.show("", animate = true)
        showLine(false)
        switchMode(Mode.Finished) {
            afterLine.text = after.orEmpty()
            afterLine.visibility = if (after.isNullOrEmpty()) GONE else VISIBLE
            val endedAt = state?.endedAt ?: System.currentTimeMillis()
            finishedTitle.text = context.getString(if (state?.early == true) R.string.lock_finished_early_title else R.string.lock_finished_title, formatEnd(context, endedAt))
            subline.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_AUTO
        }
        setButton(if (keyguardLocked) ACTION_UNLOCK else ACTION_CLOSE, if (keyguardLocked) R.string.lock_unlock else R.string.lock_close, accent = false)
    }

    private fun setButton(action: Int, title: Int, accent: Boolean) {
        control.holdMs = 0L
        controlAction = action
        control.title = context.getString(title)
        control.fill = if (accent) palette.accent else palette.track
        control.ink = if (accent) palette.lightInk else palette.text
    }

    private fun onControl() {
        when (controlAction) {
            ACTION_UNLOCK -> delegate.onUnlock()
            ACTION_CLOSE -> delegate.onClose()
        }
    }

    private fun showLine(show: Boolean) {
        if (lineShown == show && (line.visibility == VISIBLE) == show) return
        lineShown = show
        val incoming: View = if (show) line else control
        val outgoing: View = if (show) control else line
        outgoing.animate().cancel()
        incoming.animate().cancel()
        if (!isLaidOut || !animatorsEnabled) {
            outgoing.visibility = INVISIBLE
            outgoing.alpha = 1f
            incoming.visibility = VISIBLE
            incoming.alpha = 1f
            return
        }
        outgoing.animate().alpha(0f).setStartDelay(0L).setDuration(EXIT_MS).setInterpolator(EXIT).withEndAction {
            outgoing.visibility = INVISIBLE
            outgoing.alpha = 1f
        }.start()
        incoming.alpha = 0f
        incoming.visibility = VISIBLE
        incoming.animate().alpha(1f).setStartDelay(ENTER_DELAY_MS).setDuration(ENTER_MS).setInterpolator(ENTER).start()
    }

    private fun switchMode(next: Mode, update: (swap: Boolean) -> Unit) {
        if (mode == next) {
            if (pendingUpdate != null) pendingUpdate = update else update(false)
            return
        }
        val previous = mode
        mode = next
        announce = previous != Mode.None
        if (next == Mode.Locked) controlAction = ACTION_NONE
        val paused = next == Mode.Paused
        val finished = next == Mode.Finished
        val apply = {
            pausedLabel.visibility = if (paused) VISIBLE else if (finished) GONE else INVISIBLE
            heroText.visibility = if (finished) GONE else VISIBLE
            subline.visibility = if (finished) GONE else VISIBLE
            balance.visibility = if (finished) GONE else INVISIBLE
            lockAgain.visibility = INVISIBLE
            finishedTitle.visibility = if (finished) VISIBLE else GONE
            finishedBody.visibility = if (finished) VISIBLE else GONE
            afterLine.visibility = if (finished && !afterText.isNullOrEmpty()) VISIBLE else GONE
            trimHero()
        }
        if (previous == Mode.None || !isLaidOut || !animatorsEnabled) {
            content.animate().cancel()
            content.alpha = 1f
            pendingUpdate = null
            apply()
            update(true)
            return
        }
        pendingUpdate = update
        content.animate().cancel()
        content.animate().alpha(0f).setStartDelay(0L).setDuration(EXIT_MS).setInterpolator(EXIT).withEndAction {
            apply()
            pendingUpdate?.invoke(true)
            pendingUpdate = null
            announceMode()
            content.animate().alpha(1f).setStartDelay(ENTER_DELAY_MS).setDuration(ENTER_MS).setInterpolator(ENTER).start()
        }.start()
    }

    private fun trimHero() {
        heroText.trimToCaps(heroText.capInsets(), above = HERO_GAP, below = HERO_GAP)
    }

    private fun setHero(leftMs: Long, endAt: Long) {
        heroText.text = formatCountdown(leftMs)
        val minute = (leftMs / 60_000).coerceAtLeast(1)
        if (minute != spokenMinute) {
            spokenMinute = minute
            heroText.contentDescription = context.getString(
                R.string.lock_left_description,
                spokenDuration(context, minute * 60_000L),
                formatEnd(context, endAt),
            )
        }
    }

    private fun setPauseHero(ms: Long) {
        heroText.text = formatCountdown(ms)
        spokenMinute = -1
        heroText.contentDescription = context.getString(R.string.lock_paused_description, spokenDuration(context, ms))
    }

    private companion object {
        const val HERO_GAP = 16
        const val ACTION_NONE = 0
        const val ACTION_HOLD = 1
        const val ACTION_UNLOCK = 2
        const val ACTION_CLOSE = 3
        const val EXIT_MS = 140L
        const val ENTER_MS = 260L
        const val ENTER_DELAY_MS = 40L
        val ENTER = PathInterpolator(0.32f, 0.72f, 0f, 1f)
        val EXIT = PathInterpolator(0.4f, 0f, 1f, 1f)
    }
}
