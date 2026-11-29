package vadiole.brick.ui.start

import android.content.Context
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import vadiole.brick.BrickApp
import vadiole.brick.R
import vadiole.brick.session.Requirement
import vadiole.brick.ui.kit.ActionButton
import vadiole.brick.ui.kit.Colors
import vadiole.brick.ui.kit.Link
import vadiole.brick.ui.kit.Sheet
import vadiole.brick.ui.kit.StepList
import vadiole.brick.ui.kit.dp
import vadiole.brick.ui.kit.linear
import vadiole.brick.ui.kit.swap
import vadiole.brick.ui.setup.Maker

class KeepRunningSheet(context: Context, colors: Colors, private val actions: Actions) : Sheet(context, colors, R.string.card_keep_running) {
    interface Actions {
        fun allowBackground()
        fun open(maker: Maker)
        fun link(url: String)
        fun finishGuide(manual: Boolean)
    }

    private val maker = Maker.current
    private val manual = maker.manual.isNotEmpty()
    private val steps = StepList(context, colors)
    private var done: Boolean? = null

    init {
        val body = if (maker.label != 0) context.getString(R.string.keep_running_body_maker, context.getString(maker.label)) else context.getString(R.string.keep_running_body)
        header(context.getText(R.string.card_keep_running), body)
        if (maker.readable) steps.step(context.getText(R.string.keep_running_first))
        maker.manual.forEach { steps.step(context.getText(it)) }
        detail.addView(steps, linear(MATCH_PARENT, WRAP_CONTENT))
        detail.addView(Link(context, colors, R.string.guide_link) { actions.link(maker.killUrl) }, linear(WRAP_CONTENT, WRAP_CONTENT, top = dp(12) - (dp(48) - dp(20)) / 2))
    }

    override fun refresh() {
        val now = BrickApp.engine.readiness.isMet(Requirement.Battery)
        if (now == done) return
        val first = done == null
        done = now
        if (maker.readable) steps.done(0, now)
        val todo = maker.readable && !now
        val primary = ActionButton(context, colors, ActionButton.Kind.Filled, ActionButton.Size.Medium)
        val secondary = ActionButton(context, colors, ActionButton.Kind.Text, ActionButton.Size.Medium)
        when {
            todo -> {
                primary.setText(R.string.keep_running_allow)
                primary.setOnClickListener { actions.allowBackground() }
                secondary.setText(R.string.kit_not_now)
                secondary.setOnClickListener { dismiss() }
            }
            manual -> {
                primary.setText(maker.open)
                primary.setOnClickListener { actions.open(maker) }
                secondary.setText(R.string.setup_done)
                secondary.setOnClickListener { actions.finishGuide(manual = true) }
            }
            else -> {
                primary.setText(R.string.setup_done)
                primary.setOnClickListener { actions.finishGuide(manual = false) }
            }
        }
        val second = if (todo || manual) secondary else null
        if (first) actions(primary, second) else swapActions(primary, second)
    }
}
