package vadiole.brick.ui.start

import android.content.Context
import android.widget.Button
import android.widget.RadioButton
import android.widget.RadioGroup
import vadiole.brick.R
import vadiole.brick.ui.common.DurationRoller
import vadiole.brick.ui.common.Palette
import vadiole.brick.session.Preset
import vadiole.brick.session.Presets
import vadiole.brick.ui.common.Page
import vadiole.brick.ui.common.formatDuration
import vadiole.brick.ui.common.formatEnd
import vadiole.brick.ui.common.presetRule
import vadiole.brick.ui.common.presetSummary

class StartScreen(
    context: Context,
    durationMs: Long,
    preset: Preset,
    private val delegate: Delegate,
) : Page(context) {
    interface Delegate {
        fun onStartRequested(durationMs: Long, preset: Preset)
        fun onFixNotifications()
        fun onFixLockScreen()
    }

    enum class Blocker { None, LockScreen, Notifications }

    private val picker = DurationRoller(context, Palette(context.resources.configuration.isNightModeActive)).apply {
        setValue((durationMs / 60_000L).toInt())
        label = { m -> if (m % 60 == 0) context.getString(R.string.duration_hours, m / 60) else (m % 60).toString() }
        onValueChanged = { renderRules() }
    }
    private val presets = RadioGroup(context).apply {
        Presets.all.forEachIndexed { index, value ->
            addView(RadioButton(context).apply {
                id = index + 1
                text = context.getString(R.string.start_preset_option, context.getString(value.name), presetSummary(context, value))
            })
        }
        check(Presets.all.indexOfFirst { it.id == preset.id }.coerceAtLeast(0) + 1)
        setOnCheckedChangeListener { _, _ -> renderRules() }
    }
    private val endText = text()
    private val pauseText = text()
    private val reachText = text(R.string.start_rule_reach)
    private val blockerText = text()
    private val startButton = Button(context).apply { setOnClickListener { onStartClicked() } }
    private var blocker = Blocker.None
    private val minuteTick = object : Runnable {
        override fun run() {
            renderRules()
            postDelayed(this, 60_000L - System.currentTimeMillis() % 60_000L)
        }
    }

    private val durationMs get() = picker.value * 60_000L
    private val preset get() = Presets.all[presets.checkedRadioButtonId - 1]

    init {
        add(
            text(R.string.start_duration_label),
            picker,
            text(R.string.start_preset_label),
            presets,
            endText,
            pauseText,
            reachText,
            text(R.string.start_rule_usable),
            text(R.string.start_rule_final),
            blockerText,
            startButton,
        )
        bind(Blocker.None)
    }

    fun bind(blocker: Blocker) {
        this.blocker = blocker
        blockerText.visibility = if (blocker == Blocker.None) GONE else VISIBLE
        when (blocker) {
            Blocker.None -> startButton.setText(R.string.start_button)
            Blocker.LockScreen -> {
                blockerText.setText(R.string.start_lock_screen_needed)
                startButton.setText(R.string.start_open_settings)
            }
            Blocker.Notifications -> {
                blockerText.setText(R.string.start_notifications_needed)
                startButton.setText(R.string.allow_notifications)
            }
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        minuteTick.run()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(minuteTick)
        super.onDetachedFromWindow()
    }

    private fun onStartClicked() = when (blocker) {
        Blocker.None -> delegate.onStartRequested(durationMs, preset)
        Blocker.LockScreen -> delegate.onFixLockScreen()
        Blocker.Notifications -> delegate.onFixNotifications()
    }

    private fun renderRules() {
        val end = formatEnd(context, System.currentTimeMillis() + durationMs)
        endText.text = context.getString(R.string.start_rule_end, end)
        pauseText.text = presetRule(context, preset, durationMs, end)
        reachText.visibility = if (preset.rules.pauseCount(durationMs) == 0) GONE else VISIBLE
    }

}
