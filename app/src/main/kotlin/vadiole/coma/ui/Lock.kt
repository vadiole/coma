package vadiole.coma.ui

import android.content.Context
import android.graphics.Insets
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import vadiole.coma.R
import vadiole.coma.session.EndEarly
import vadiole.coma.session.EndKind
import vadiole.coma.session.LockState
import vadiole.coma.session.Pause
import vadiole.coma.ui.common.ActionButton
import vadiole.coma.ui.common.ActionButton.Kind
import vadiole.coma.ui.common.Colors
import vadiole.coma.ui.common.Column
import vadiole.coma.ui.common.Haptics
import vadiole.coma.ui.common.HeroText
import vadiole.coma.ui.common.KeptShape
import vadiole.coma.ui.common.Motion
import vadiole.coma.ui.common.Screen
import vadiole.coma.ui.common.Type
import vadiole.coma.ui.common.animatorDurationScale
import vadiole.coma.ui.common.animatorsEnabled
import vadiole.coma.ui.common.dp
import vadiole.coma.ui.common.formatCountdown
import vadiole.coma.ui.common.formatDuration
import vadiole.coma.ui.common.formatEnd
import vadiole.coma.ui.common.onBars
import vadiole.coma.ui.common.spokenDuration
import vadiole.coma.ui.common.text
import kotlin.math.max
import kotlin.math.min

class LockScreen(context: Context, private val colors: Colors, private val delegate: Delegate) : Screen(context, colors, R.string.channel_session) {
    interface Delegate {
        fun onEmergencyPause()
        fun onEndEarly()
        fun onUnlock()
        fun onLockNow()
        fun onKeepLocked()
        fun onDone()
    }

    private enum class Action { None, Pause, Unlock, LockNow, KeepLocked, EndEarly, Done }

    private enum class Hero { Lock, Pause, Wait }

    private class Face(
        val label: String,
        val hero: Hero,
        val heroMs: Long,
        val endAt: Long,
        val sub: String,
        val slot: Action,
        val slotKind: Kind,
        val slotLabel: String,
        val slotEnabled: Boolean,
        val under: Action,
        val underLabel: String,
        val note: String,
    )

    private val label = text(context, Type.titleMedium, colors.onSurfaceVariant).apply {
        gravity = Gravity.CENTER
        textAlignment = TEXT_ALIGNMENT_CENTER
        maxLines = 2
    }
    private val hero = HeroText(context, colors.onSurface)
    private val kept = KeptShape(context, colors).apply { visibility = INVISIBLE }
    private val sub = text(context, Type.bodyLarge, colors.onSurfaceVariant).apply {
        gravity = Gravity.CENTER
        textAlignment = TEXT_ALIGNMENT_CENTER
        maxLines = 2
    }
    private val slot = ActionButton(context, colors, Kind.Tonal, ActionButton.Size.Medium).apply {
        setOnClickListener { act(slotAction) }
    }
    private val under = ActionButton(context, colors, Kind.Text, ActionButton.Size.Medium).apply {
        alpha = 0f
        visibility = INVISIBLE
        setOnClickListener { act(underAction) }
    }
    private val note = text(context, Type.bodyLarge, colors.onSurfaceVariant).apply {
        gravity = Gravity.CENTER
        textAlignment = TEXT_ALIGNMENT_CENTER
        maxLines = 2
    }
    private val body = Body()

    private var face: Face? = null
    private var slotAction = Action.None
    private var underAction = Action.None
    private var spokenKey = ""

    var ended = false
        private set
    var entered = false
        private set
    var endLabel = ""
    private var keptSpoken = ""
        private set
    private var waitingToEnter = false
    private var visibleNow = false

    init {
        addView(body, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        kept.onSettled = { if (visibleNow) Haptics.confirm(kept) }
    }

    val countdownMs: Long? get() = if (ended) null else face?.heroMs

    fun setVisibleNow(visible: Boolean) {
        visibleNow = visible
        kept.idle = visible && ended && entered
        if (visible && waitingToEnter) enter()
    }

    fun render(state: LockState.Active, keyguardLocked: Boolean) {
        if (ended) return
        val next = face(state, keyguardLocked)
        apply(next, animate = face != null && isLaidOut)
        face = next
    }

    private fun face(state: LockState.Active, keyguardLocked: Boolean): Face {
        val res = context
        return when (state) {
            is LockState.Locked -> {
                val pause = state.pause
                val (slotLabel, enabled) = when (pause) {
                    is Pause.Available -> res.getString(R.string.emergency_pause) to true
                    is Pause.NotYet -> res.getString(R.string.next_pause_at, formatEnd(res, pause.at)) to false
                    Pause.NoneLeft -> res.getString(R.string.no_pauses_left) to false
                    Pause.NoPauses -> res.getString(R.string.no_emergency_pause) to false
                }
                val canEnd = state.endEarly is EndEarly.Available
                Face(
                    label = "",
                    hero = Hero.Lock,
                    heroMs = state.leftMs,
                    endAt = state.endAt,
                    sub = res.getString(R.string.locked_until, formatEnd(res, state.endAt)),
                    slot = if (enabled) Action.Pause else Action.None,
                    slotKind = Kind.Tonal,
                    slotLabel = slotLabel,
                    slotEnabled = enabled,
                    under = if (canEnd) Action.EndEarly else Action.None,
                    underLabel = if (canEnd) res.getString(R.string.lock_end_early) else "",
                    note = strictNote(state.endEarly),
                )
            }
            is LockState.Reserved -> Face(
                label = res.getString(R.string.pause_ready),
                hero = Hero.Lock,
                heroMs = state.leftMs,
                endAt = state.endAt,
                sub = res.getString(R.string.lock_unlock_for, formatDuration(res, state.pauseMs)),
                slot = Action.Unlock,
                slotKind = Kind.Filled,
                slotLabel = res.getString(R.string.unlock),
                slotEnabled = true,
                under = Action.KeepLocked,
                underLabel = res.getString(R.string.keep_locked),
                note = "",
            )
            is LockState.Paused -> {
                val pauseShown = !state.endsLock
                val canEnd = state.endEarly is EndEarly.Available
                val subText = if (state.endsLock) {
                    res.getString(R.string.lock_ends_at, formatEnd(res, state.endAt))
                } else {
                    res.getString(R.string.locks_again_at, formatEnd(res, state.pauseEndAt))
                }
                if (keyguardLocked) {
                    Face(
                        label = res.getString(R.string.pause_ready),
                        hero = Hero.Lock,
                        heroMs = state.leftMs,
                        endAt = state.endAt,
                        sub = subText,
                        slot = Action.Unlock,
                        slotKind = Kind.Filled,
                        slotLabel = res.getString(R.string.unlock),
                        slotEnabled = true,
                        under = Action.KeepLocked,
                        underLabel = res.getString(R.string.keep_locked),
                        note = "",
                    )
                } else {
                    Face(
                        label = res.getString(R.string.paused),
                        hero = if (pauseShown) Hero.Pause else Hero.Lock,
                        heroMs = if (pauseShown) state.pauseLeftMs else state.leftMs,
                        endAt = state.endAt,
                        sub = subText,
                        slot = Action.LockNow,
                        slotKind = Kind.Filled,
                        slotLabel = res.getString(R.string.lock_now),
                        slotEnabled = true,
                        under = if (canEnd) Action.EndEarly else Action.None,
                        underLabel = if (canEnd) res.getString(R.string.lock_end_early) else "",
                        note = strictNote(state.endEarly),
                    )
                }
            }
            is LockState.EndingEarly -> Face(
                label = res.getString(R.string.ending_early),
                hero = Hero.Wait,
                heroMs = state.waitLeftMs,
                endAt = state.endsEarlyAt,
                sub = res.getString(R.string.ends_at, formatEnd(res, state.endsEarlyAt)),
                slot = Action.KeepLocked,
                slotKind = Kind.Tonal,
                slotLabel = res.getString(R.string.keep_locked),
                slotEnabled = true,
                under = Action.None,
                underLabel = "",
                note = "",
            )
        }
    }

    private fun strictNote(endEarly: EndEarly) = if (endEarly is EndEarly.Strict) context.getString(R.string.strict_line) else ""

    private fun apply(next: Face, animate: Boolean) {
        val previous = face
        val motion = animate && animatorsEnabled
        swapText(label, next.label, motion)
        swapText(sub, next.sub, motion)
        val time = formatCountdown(next.heroMs)
        if (previous != null && previous.hero != next.hero && motion) {
            swap(hero) { hero.text = time }
        } else if (heroSwapping) {
            pendingHero = time
        } else {
            hero.text = time
        }
        describeHero(next)
        slotAction = next.slot
        slot.change(next.slotKind, next.slotLabel, next.slotEnabled, motion)
        setUnder(next.under, next.underLabel, motion)
        swapText(note, next.note, motion)
        val key = next.label + next.hero + next.slot
        if (previous != null && previous.label + previous.hero + previous.slot != key) {
            accessibilityPaneTitle = next.label.ifEmpty { hero.contentDescription?.toString() ?: next.sub }
        }
    }

    private var underText: String? = null
    private val targets = HashMap<View, String>()
    private var pendingHero: String? = null
    private var heroSwapping = false

    private fun describeHero(face: Face) {
        val res = context
        val minute = ((face.heroMs + 59_999) / 60_000L).coerceAtLeast(1)
        val spoken = when (face.hero) {
            Hero.Lock -> spokenDuration(res, if (face.heroMs < 60_000L) face.heroMs / 1000L * 1000L else face.heroMs / 60_000L * 60_000L)
            else -> spokenDuration(res, face.heroMs / 1000L * 1000L)
        }
        val key = "${face.hero}:${if (face.hero == Hero.Lock && face.heroMs >= 60_000L) minute else face.heroMs / 15_000L}"
        if (key == spokenKey) return
        spokenKey = key
        hero.contentDescription = when (face.hero) {
            Hero.Lock -> res.getString(R.string.lock_left_description, spoken)
            Hero.Pause -> res.getString(R.string.lock_paused_description, spoken)
            Hero.Wait -> res.getString(R.string.lock_wait_description, spoken)
        }
    }

    private fun setUnder(action: Action, text: String, animate: Boolean) {
        if (action == underAction && text == underText) return
        underAction = action
        underText = text
        val shown = action != Action.None
        under.isClickable = shown
        under.importantForAccessibility = if (shown) IMPORTANT_FOR_ACCESSIBILITY_AUTO else IMPORTANT_FOR_ACCESSIBILITY_NO
        under.animate().cancel()
        if (!animate) {
            if (shown) under.change(Kind.Text, text, animate = false)
            under.alpha = if (shown) 1f else 0f
            under.visibility = if (shown) VISIBLE else INVISIBLE
            return
        }
        if (!shown) {
            under.animate().alpha(0f).setStartDelay(0L).setDuration((OUT_MS * under.alpha).toLong()).setInterpolator(Motion.accelerate)
                .withEndAction { under.visibility = INVISIBLE }.start()
            return
        }
        if (under.visibility != VISIBLE || under.alpha == 0f) {
            under.change(Kind.Text, text, animate = false)
            under.visibility = VISIBLE
            under.animate().alpha(1f).setStartDelay(OUT_MS).setDuration(IN_MS).setInterpolator(Motion.decelerate).start()
        } else {
            under.alpha = 1f
            under.change(Kind.Text, text, animate = true)
        }
    }

    private fun swapText(view: TextView, value: String, animate: Boolean) {
        if ((targets[view] ?: view.text.toString()) == value) return
        targets[view] = value
        if (!animate) {
            view.animate().cancel()
            view.text = value
            view.alpha = 1f
            return
        }
        swap(view) { view.text = value }
    }

    private fun swap(view: View, apply: () -> Unit) {
        view.animate().cancel()
        if (view === hero) heroSwapping = true
        view.animate().alpha(0f).setStartDelay(0L).setDuration((OUT_MS * view.alpha).toLong()).setInterpolator(Motion.accelerate).withEndAction {
            apply()
            if (view === hero) {
                pendingHero?.let { hero.text = it }
                pendingHero = null
                heroSwapping = false
            }
            view.animate().alpha(1f).setStartDelay(0L).setDuration(IN_MS).setInterpolator(Motion.decelerate).start()
        }.start()
    }

    private fun act(action: Action) {
        when (action) {
            Action.Pause -> delegate.onEmergencyPause()
            Action.Unlock -> delegate.onUnlock()
            Action.LockNow -> delegate.onLockNow()
            Action.KeepLocked -> delegate.onKeepLocked()
            Action.EndEarly -> delegate.onEndEarly()
            Action.Done -> delegate.onDone()
            Action.None -> Unit
        }
    }

    fun end(finished: LockState.Finished, atZero: Boolean, label: String?, played: Boolean) {
        if (ended) return
        ended = true
        endLabel = label ?: when {
            finished.kind == EndKind.Early -> context.getString(R.string.ended_early)
            atZero -> ""
            else -> context.getString(R.string.ended_at, formatEnd(context, finished.endedAt))
        }
        val time = formatDuration(context, finished.keptMs)
        kept.setText(time)
        keptSpoken = spokenDuration(context, if (finished.keptMs < 60_000L) finished.keptMs else finished.keptMs / 60_000L * 60_000L)
        kept.contentDescription = context.getString(R.string.duration_locked, keptSpoken)
        slotAction = Action.None
        underAction = Action.None
        under.isClickable = false
        under.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        if (played || !isLaidOut) {
            showKept(play = !played)
            return
        }
        if (atZero && animatorsEnabled) {
            hero.animate().cancel()
            hero.alpha = 1f
            hero.text = formatCountdown(0L)
            fadeOut(slot)
            fadeOut(under)
            fadeOut(note)
            postDelayed(leaveZero, (ZERO_HOLD_MS * animatorDurationScale).toLong())
        } else {
            showKept(play = true)
        }
    }

    private fun fadeOut(view: View) {
        view.isClickable = false
        view.animate().cancel()
        view.animate().alpha(0f).setStartDelay(0L).setDuration(OUT_MS).setInterpolator(Motion.accelerate).start()
    }

    private val leaveZero = Runnable {
        if (!isAttachedToWindow) return@Runnable
        sub.animate().cancel()
        sub.animate().alpha(0f).setStartDelay(0L).setDuration(ZERO_OUT_MS).setInterpolator(Motion.fade).start()
        hero.pivotX = hero.width / 2f
        hero.pivotY = hero.height / 2f
        hero.animate().cancel()
        hero.animate().alpha(0f).scaleX(ZERO_SCALE).scaleY(ZERO_SCALE).setStartDelay(0L).setDuration(ZERO_OUT_MS).setInterpolator(Motion.accelerate).withEndAction {
            showKept(play = true)
        }.start()
    }

    private fun showKept(play: Boolean) {
        removeCallbacks(leaveZero)
        hero.animate().cancel()
        hero.visibility = INVISIBLE
        hero.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        kept.visibility = VISIBLE
        body.ended = true
        label.animate().cancel()
        label.text = endLabel
        sub.animate().cancel()
        sub.text = context.getString(R.string.lock_kept)
        sub.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        slot.animate().cancel()
        slot.change(Kind.Filled, context.getString(R.string.done), animate = false)
        slotAction = Action.Done
        under.animate().cancel()
        under.alpha = 0f
        under.visibility = INVISIBLE
        note.animate().cancel()
        note.visibility = GONE
        accessibilityPaneTitle = if (endLabel.isEmpty()) kept.contentDescription.toString() else context.getString(R.string.lock_end_announce, endLabel, keptSpoken)
        if (!play) {
            settle()
            return
        }
        label.alpha = 0f
        sub.alpha = 0f
        slot.alpha = 0f
        slot.isClickable = false
        kept.prepare()
        waitingToEnter = true
        if (visibleNow) enter()
    }

    private fun settle() {
        entered = true
        waitingToEnter = false
        kept.settle()
        label.alpha = 1f
        sub.alpha = 1f
        slot.alpha = 1f
        slot.translationY = 0f
        slot.isClickable = true
        kept.idle = visibleNow
    }

    private fun enter() {
        if (!waitingToEnter) return
        if (!animatorsEnabled) {
            settle()
            Haptics.confirm(kept)
            return
        }
        waitingToEnter = false
        entered = true
        val scale = animatorDurationScale
        label.animate().alpha(1f).setStartDelay(0L).setDuration(IN_MS).setInterpolator(Motion.decelerate).start()
        kept.play()
        kept.idle = visibleNow
        sub.animate().alpha(1f).setStartDelay((CAPTION_AT_MS * scale).toLong()).setDuration(CAPTION_FADE_MS).setInterpolator(Motion.fade).start()
        postDelayed({
            slot.isClickable = true
            slot.translationY = dp(RISE)
            slot.animate().alpha(1f).setStartDelay(0L).setDuration(DONE_FADE_MS).setInterpolator(Motion.fade).start()
            rise.value = dp(RISE)
            rise.animateTo(0f)
        }, ((CAPTION_AT_MS + DONE_AFTER_CAPTION_MS) * scale).toLong())
    }

    private val rise = Motion.spatialDefault.animator(0.5f) { slot.translationY = it }

    var angle: Float
        get() = kept.angle
        set(value) {
            kept.angle = value
        }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        rise.snapTo(0f)
        slot.translationY = 0f
    }

    private inner class Body : ViewGroup(context) {
        var ended = false
            set(value) {
                field = value
                requestLayout()
            }

        private var bars = Insets.NONE

        init {
            clipChildren = false
            addView(label)
            addView(hero)
            addView(kept)
            addView(sub)
            addView(slot)
            addView(under)
            addView(note)
            onBars {
                bars = it
                requestLayout()
            }
        }

        private fun exactly(size: Int) = MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY)

        private fun atMost(size: Int) = MeasureSpec.makeMeasureSpec(max(0, size), MeasureSpec.AT_MOST)

        private var wide = false

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val width = MeasureSpec.getSize(widthMeasureSpec)
            val height = MeasureSpec.getSize(heightMeasureSpec)
            setMeasuredDimension(width, height)
            val room = width - bars.left - bars.right
            wide = room > height && height - bars.top - bars.bottom < dp(SHORT)
            val column = if (wide) min(room / 2, dp(Column.MAX_WIDTH)) else min(width - 2 * max(bars.left, bars.right), dp(Column.MAX_WIDTH))
            val inner = column - 2 * dp(SIDE)
            slot.measure(exactly(inner), exactly(dp(BUTTON)))
            under.measure(exactly(inner), exactly(dp(BUTTON)))
            note.measure(exactly(inner), atMost(height))
            label.measure(exactly(inner), atMost(height))
            sub.measure(exactly(inner), atMost(height))
            hero.measure(exactly(inner), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED))
            val region = if (wide) height - bars.top - bars.bottom else height - bars.top - bottomBlock()
            val fixed = label.measuredHeight + 2 * dp(GAP) + sub.measuredHeight
            kept.measure(atMost(inner), atMost(region - fixed - dp(SHAPE_ROOM)))
        }

        private fun underRow() = max(dp(BUTTON), note.measuredHeight)

        private fun bottomBlock() = dp(BUTTON) + underRow() + dp(UNDER_GAP) + dp(SIDE) + bars.bottom

        override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
            val width = r - l
            val height = b - t
            val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
            val half = (width - bars.left - bars.right) / 2
            val center = if (!wide) (bars.left + width - bars.right) / 2 else bars.left + half / 2 + if (rtl) half else 0
            val actions = if (!wide) center else bars.left + half / 2 + if (rtl) 0 else half
            val buttons = dp(BUTTON) + underRow() + dp(UNDER_GAP)
            val slotTop = if (wide) bars.top + (height - bars.top - bars.bottom - buttons) / 2 else height - bars.bottom - dp(SIDE) - buttons
            val underTop = slotTop + dp(BUTTON) + dp(UNDER_GAP)
            place(slot, actions - slot.measuredWidth / 2, slotTop)
            place(under, actions - under.measuredWidth / 2, underTop)
            place(note, actions - note.measuredWidth / 2, underTop + (underRow() - note.measuredHeight) / 2)
            val middle = if (ended) kept.measuredHeight else hero.measuredHeight
            val content = label.measuredHeight + dp(GAP) + middle + dp(GAP) + sub.measuredHeight
            val region = if (wide) height - bars.top - bars.bottom else slotTop - bars.top
            val pad = if (wide) 0 else (region - content).coerceIn(0, dp(PAD))
            var y = bars.top + max(0, (region - content - pad) / 2)
            place(label, center - label.measuredWidth / 2, y)
            y += label.measuredHeight + dp(GAP)
            place(hero, center - hero.measuredWidth / 2, y + (middle - hero.measuredHeight) / 2)
            place(kept, center - kept.measuredWidth / 2, y + (middle - kept.measuredHeight) / 2)
            y += middle + dp(GAP)
            place(sub, center - sub.measuredWidth / 2, y)
        }

        private fun place(view: View, x: Int, y: Int) = view.layout(x, y, x + view.measuredWidth, y + view.measuredHeight)
    }

    private companion object {
        const val SIDE = 16
        const val GAP = 16
        const val PAD = 40
        const val BUTTON = 56
        const val UNDER_GAP = 4
        const val SHAPE_ROOM = 16
        const val SHORT = 480
        const val OUT_MS = 80L
        const val IN_MS = 160L
        const val ZERO_HOLD_MS = 450L
        const val ZERO_OUT_MS = 160L
        const val ZERO_SCALE = 0.9f
        const val CAPTION_AT_MS = 280L
        const val CAPTION_FADE_MS = 240L
        const val DONE_AFTER_CAPTION_MS = 220L
        const val DONE_FADE_MS = 200L
        const val RISE = 12f
    }
}
