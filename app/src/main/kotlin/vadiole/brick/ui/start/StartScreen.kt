package vadiole.brick.ui.start

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.text.SpannableString
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.animation.PathInterpolator
import android.widget.LinearLayout
import android.widget.ScrollView
import vadiole.brick.BrickApp
import vadiole.brick.R
import vadiole.brick.session.EndReason
import vadiole.brick.session.Preset
import vadiole.brick.session.Presets
import vadiole.brick.session.StartCard
import vadiole.brick.session.StartInfo
import vadiole.brick.ui.common.Copy
import vadiole.brick.ui.kit.DurationRoller
import vadiole.brick.ui.common.formatDuration
import vadiole.brick.ui.common.formatEnd
import vadiole.brick.ui.common.formatMinutes
import vadiole.brick.ui.common.formatTime
import vadiole.brick.ui.common.spokenDuration
import vadiole.brick.ui.kit.ActionButton
import vadiole.brick.ui.kit.ButtonGroup
import vadiole.brick.ui.kit.Card
import vadiole.brick.ui.kit.Colors
import vadiole.brick.ui.kit.FitText
import vadiole.brick.ui.kit.IconButton
import vadiole.brick.ui.kit.Scaffold
import vadiole.brick.ui.kit.Screen
import vadiole.brick.ui.kit.TopBar
import vadiole.brick.ui.kit.Type
import vadiole.brick.ui.kit.animatorsEnabled
import vadiole.brick.ui.kit.dp
import vadiole.brick.ui.kit.linear
import vadiole.brick.ui.kit.swap
import vadiole.brick.ui.kit.text
import vadiole.brick.ui.undo.UndoScreen

class StartScreen(
    context: Context,
    private val colors: Colors,
    minutes: Int,
    preset: Preset,
    private val actions: Actions,
) : Screen(context, colors, R.string.app_name) {
    interface Actions {
        fun lock(minutes: Int, preset: Preset)
        fun settings()
        fun allowLocking()
        fun keepRunning()
        fun fullScreenTimer()
    }

    private val engine get() = BrickApp.engine
    var preset = preset
        private set
    private val bar = TopBar(context, colors, action = IconButton(context, colors, R.drawable.ic_settings, R.string.settings_title).apply {
        setOnClickListener { actions.settings() }
    })
    private val slot = CardSlot(context)
    private val levels = ButtonGroup(context, colors, Presets.all.map { context.getString(it.name) }, Presets.all.indexOf(preset).coerceAtLeast(0)) { index ->
        this.preset = Presets.all[index]
        line.swap(Levels.line(context, this.preset, strict))
        paint()
    }.apply { contentDescription = context.getString(R.string.start_pause_label) }
    private val line = text(context, Type.bodyMedium, colors.onSurfaceVariant).apply { minHeight = dp(20) }
    private val hero = FitText(context, Type.hero, colors.onSurface, smallest = 40f).apply {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        gravity = Gravity.CENTER_HORIZONTAL or Gravity.BOTTOM
        minHeight = dp(88)
    }
    private val until = text(context, Type.bodyLarge, colors.onSurfaceVariant).apply {
        gravity = Gravity.CENTER
        textAlignment = TEXT_ALIGNMENT_CENTER
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    private val roller = DurationRoller(context, colors)
    private val notice = text(context, Type.bodyMedium, colors.onSurfaceVariant).apply {
        gravity = Gravity.CENTER
        textAlignment = TEXT_ALIGNMENT_CENTER
        alpha = 0f
        minHeight = dp(20)
        accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
    }
    private val button = ActionButton(context, colors, ActionButton.Kind.Filled, ActionButton.Size.Medium)
    private val scroll: ScrollView
    private val column: View
    private var strict = false
    private var counting = false
    private var reserve = false
    private val minuteTick = Runnable { paint() }
    private val hideNotice = Runnable { notice.animate().alpha(0f).setDuration(NOTICE_OUT_MS).setInterpolator(FADE).start() }

    val minutes: Int get() = roller.value

    init {
        roller.setValue(minutes)
        roller.describe = { m -> context.getString(R.string.roller_state, spokenDuration(context, m * 60_000L), endText(m)) }
        roller.stopActionLabel = { m -> context.getString(R.string.roller_set_to, spokenDuration(context, m * 60_000L)) }
        roller.contentDescription = context.getString(R.string.roller_label)
        roller.onValueChanged = { paint() }
        button.setOnClickListener { actions.lock(roller.value, this.preset) }
        val page = Scaffold(context, colors, bar, fill = true)
        val column = page.column
        column.addView(slot, linear())
        column.addView(View(context), linear(height = 0, weight = 1f))
        val label = text(context, Type.titleSmall, colors.onSurfaceVariant, R.string.start_pause_label).apply {
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        column.addView(label, linear(top = dp(16), bottom = dp(8)))
        column.addView(levels, linear())
        column.addView(line, linear(top = dp(8)))
        column.addView(hero, linear(top = dp(HERO_GAP)))
        column.addView(until, linear(top = dp(8)))
        column.addView(roller, linear(start = -dp(16), end = -dp(16)))
        column.addView(notice, linear(top = dp(8)))
        column.addView(button, linear(top = dp(8), bottom = dp(16)))
        addView(page, MATCH_PARENT, MATCH_PARENT)
        scroll = page.findViewById(R.id.scroll)
        this.column = column
        pinToBottom(scroll, column)
        paint()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val params = hero.layoutParams as LinearLayout.LayoutParams
        params.topMargin = dp(HERO_GAP)
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        val slotParams = slot.layoutParams as LinearLayout.LayoutParams
        val reserved = if (reserve) (bar.pillOverhang() + dp(PILL_GAP)).coerceAtLeast(0) else 0
        if (slotParams.topMargin != reserved) {
            slotParams.topMargin = reserved
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        }
        val overflow = column.measuredHeight - (scroll.measuredHeight - scroll.paddingTop - scroll.paddingBottom)
        if (overflow <= 0) return
        params.topMargin = (dp(HERO_GAP) - overflow).coerceAtLeast(dp(HERO_GAP_MIN))
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    private fun pinToBottom(scroll: ScrollView, column: View) {
        var pinned = true
        val bottom = { (column.height - scroll.height + scroll.paddingTop + scroll.paddingBottom).coerceAtLeast(0) }
        scroll.viewTreeObserver.addOnScrollChangedListener { pinned = scroll.scrollY >= bottom() - dp(1) }
        val keep = OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> if (pinned) scroll.scrollTo(0, bottom()) }
        column.addOnLayoutChangeListener(keep)
        scroll.addOnLayoutChangeListener(keep)
    }

    override fun refresh() {
        val info = engine.startInfo()
        strict = info.strict
        line.swap(Levels.line(context, preset, strict))
        if (info.gain != null) reserve = true
        if (!counting) paintTotal(info, pending = info.gain != null)
        slot.show(card(info), animate = isAttachedToWindow && isShown)
        paint()
        if (info.gain != null && hasWindowFocus()) post { countUp() }
    }

    private fun paintTotal(info: StartInfo, pending: Boolean) {
        val gain = info.gain
        val shownMs = if (pending && gain != null) gain.fromMs else info.totalMs
        bar.title = if (shownMs <= 0L && (info.firstLock || pending)) context.getString(R.string.start_first_lock) else total(shownMs)
    }

    private fun total(ms: Long) = context.getString(R.string.start_total, formatDuration(context, ms / 60_000L * 60_000L))

    private fun countUp() {
        if (counting || !isShown) return
        val gain = engine.consumeGain() ?: return
        counting = true
        val first = gain.fromMs <= 0L
        bar.title = if (first) context.getString(R.string.start_first_lock) else total(gain.fromMs)
        val fromMinutes = gain.fromMs / 60_000L
        val toMinutes = gain.toMs / 60_000L
        val run = {
            val animator = ValueAnimator.ofFloat(0f, 1f)
            animator.duration = minOf(COUNT_MAX_MS, COUNT_BASE_MS + (toMinutes - fromMinutes) * COUNT_PER_MINUTE_MS)
            animator.interpolator = STANDARD
            animator.addUpdateListener { bar.title = total((fromMinutes + ((toMinutes - fromMinutes) * (it.animatedValue as Float)).toLong()) * 60_000L) }
            animator.addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    bar.title = total(gain.toMs)
                    counting = false
                    if (!first) postDelayed({ bar.delta(null) }, DELTA_HOLD_MS)
                }
            })
            animator.start()
        }
        postDelayed({
            if (first) {
                bar.title = total(0L)
                run()
            } else {
                bar.delta(context.getString(R.string.start_delta, formatDuration(context, gain.deltaMs)))
                run()
            }
        }, COUNT_DELAY_MS)
    }

    fun flash(text: Int) {
        removeCallbacks(hideNotice)
        notice.setText(text)
        notice.animate().cancel()
        notice.animate().alpha(1f).setDuration(NOTICE_IN_MS).setInterpolator(FADE).start()
        postDelayed(hideNotice, NOTICE_IN_MS + NOTICE_HOLD_MS)
    }

    private fun card(info: StartInfo): Pair<String, Card>? = when (val card = info.card) {
        null -> null
        is StartCard.Ended -> {
            val finished = card.finished
            val title = context.getString(R.string.card_ended_title, formatTime(context, finished.endedAt))
            val key = "ended:${finished.endedAt}"
            when (finished.reason) {
                EndReason.Admin -> key to Card(context, colors, Card.Kind.Error, title, context.getString(R.string.card_admin_body)).apply {
                    action(ActionButton.Kind.Filled, R.string.step_admin_action) { actions.allowLocking() }
                    action(ActionButton.Kind.Text, R.string.kit_dismiss) { engine.dismissCard() }
                }
                EndReason.Stopped, EndReason.Restricted, EndReason.Fault -> {
                    val body = if (finished.reason == EndReason.Stopped) context.getString(R.string.card_stopped_body) else Copy.endCause(context, finished.reason)
                    key to Card(context, colors, Card.Kind.Error, title, body).apply {
                        action(ActionButton.Kind.Filled, R.string.card_keep_running) { actions.keepRunning() }
                        action(ActionButton.Kind.Text, R.string.kit_dismiss) { engine.dismissCard() }
                    }
                }
                else -> key to Card(context, colors, Card.Kind.Error, title, Copy.endCause(context, finished.reason)).apply {
                    action(ActionButton.Kind.Text, R.string.kit_dismiss) { engine.dismissCard() }
                }
            }
        }
        is StartCard.Stopped -> {
            val minutes = (card.interruptions.sumOf { it.durationMs } + 30_000L) / 60_000L
            val title = context.getString(R.string.card_gap_title, formatMinutes(context, minutes.toInt().coerceAtLeast(1)))
            "gap:${card.interruptions.size}" to Card(context, colors, Card.Kind.Error, title, context.getString(R.string.card_stopped_body)).apply {
                action(ActionButton.Kind.Filled, R.string.card_keep_running) { actions.keepRunning() }
                action(ActionButton.Kind.Text, R.string.kit_dismiss) { engine.dismissCard() }
            }
        }
        is StartCard.Offer -> "offer:${card.again}" to Card(context, colors, Card.Kind.Tonal, context.getString(R.string.offer_title), context.getString(R.string.offer_body)).apply {
            action(ActionButton.Kind.Filled, R.string.offer_turn_on) { actions.fullScreenTimer() }
            action(ActionButton.Kind.Text, if (card.again) R.string.offer_never else R.string.kit_not_now) { engine.dismissOffer() }
        }
    }

    private fun endText(minutes: Int): String =
        formatEnd(context, System.currentTimeMillis() + UndoScreen.windowMs(context, minutes * 60_000L, preset) + minutes * 60_000L)

    private fun paint() {
        val minutes = roller.value
        hero.text = units(context.getString(R.string.start_duration, minutes / 60, minutes % 60))
        until.text = context.getString(R.string.start_until, endText(minutes))
        button.text = context.getString(R.string.start_lock_for, formatMinutes(context, minutes))
        roller.stateDescription = roller.describe?.invoke(minutes)
        removeCallbacks(minuteTick)
        if (isAttachedToWindow) {
            val end = System.currentTimeMillis() + UndoScreen.windowMs(context, minutes * 60_000L, preset)
            postDelayed(minuteTick, 60_000L - end % 60_000L)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        paint()
        if (hasWindowFocus() && engine.startInfo().gain != null) post { countUp() }
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (hasWindowFocus && engine.startInfo().gain != null) post { countUp() }
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(minuteTick)
        super.onDetachedFromWindow()
    }

    private class CardSlot(context: Context) : ViewGroup(context) {
        private var key: String? = null
        private var child: View? = null
        private var wanted: Pair<String, View>? = null
        private var fraction = 0f
        private var animator: ValueAnimator? = null

        fun show(card: Pair<String, View>?, animate: Boolean) {
            wanted = card
            if (!animate || !animatorsEnabled) {
                animator?.cancel()
                animator = null
                if (card?.first != key) place(card)
                set(if (child == null) 0f else 1f)
                return
            }
            if (animator == null) step()
        }

        private fun step() {
            val target = wanted
            when {
                target?.first == key -> if (child != null && fraction < 1f) run(1f)
                child != null -> run(0f)
                else -> {
                    place(target)
                    if (target != null) run(1f)
                }
            }
        }

        private fun run(to: Float) {
            animator = ValueAnimator.ofFloat(fraction, to).apply {
                duration = SLOT_MS
                interpolator = STANDARD
                addUpdateListener { set(it.animatedValue as Float) }
                addListener(object : AnimatorListenerAdapter() {
                    private var cancelled = false

                    override fun onAnimationCancel(animation: Animator) {
                        cancelled = true
                    }

                    override fun onAnimationEnd(animation: Animator) {
                        if (cancelled) return
                        animator = null
                        if (to == 0f) place(null)
                        step()
                    }
                })
                start()
            }
        }

        private fun place(card: Pair<String, View>?) {
            child?.let(::removeView)
            child = card?.second
            key = card?.first
            card?.second?.let { addView(it) }
            set(0f)
        }

        private fun set(value: Float) {
            fraction = value
            child?.alpha = value
            requestLayout()
        }

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val width = MeasureSpec.getSize(widthMeasureSpec)
            val view = child
            if (view == null) {
                setMeasuredDimension(width, 0)
                return
            }
            view.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED))
            setMeasuredDimension(width, ((view.measuredHeight + dp(GAP)) * fraction).toInt())
        }

        override fun dispatchDraw(canvas: Canvas) {
            val save = canvas.save()
            canvas.clipRect(0, 0, width, height)
            super.dispatchDraw(canvas)
            canvas.restoreToCount(save)
        }

        override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
            val view = child ?: return
            view.layout(0, 0, r - l, view.measuredHeight)
        }
    }

    private companion object {
        const val GAP = 16
        const val HERO_GAP = 32
        const val HERO_GAP_MIN = 8
        const val PILL_GAP = 8
        const val SLOT_MS = 300L
        const val NOTICE_IN_MS = 200L
        const val NOTICE_HOLD_MS = 2600L
        const val NOTICE_OUT_MS = 300L
        const val COUNT_DELAY_MS = 500L
        const val COUNT_BASE_MS = 500L
        const val COUNT_PER_MINUTE_MS = 3L
        const val COUNT_MAX_MS = 900L
        const val DELTA_HOLD_MS = 2000L
        val STANDARD = PathInterpolator(0.2f, 0f, 0f, 1f)
        val FADE = PathInterpolator(0.34f, 0.8f, 0.34f, 1f)

        fun units(text: String): CharSequence {
            val spanned = SpannableString(text)
            var i = 0
            while (i < text.length) {
                if (text[i].isDigit()) {
                    i++
                    continue
                }
                val from = i
                while (i < text.length && !text[i].isDigit()) i++
                spanned.setSpan(RelativeSizeSpan(0.5f), from, i, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            return spanned
        }
    }
}
