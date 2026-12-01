package vadiole.coma.ui

import android.content.Context
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import vadiole.coma.ComaApp
import vadiole.coma.R
import vadiole.coma.session.Requirement
import vadiole.coma.ui.common.ActionButton
import vadiole.coma.ui.common.ActionButton.Kind
import vadiole.coma.ui.common.Colors
import vadiole.coma.ui.common.Link
import vadiole.coma.ui.common.Maker
import vadiole.coma.ui.common.Sheet
import vadiole.coma.ui.common.StepList
import vadiole.coma.ui.common.dp
import vadiole.coma.ui.common.linear
import vadiole.coma.ui.common.swap

class KeepRunningSheet(context: Context, colors: Colors, private val actions: Actions) : Sheet(context, colors, R.string.keep_running) {
    interface Actions {
        fun allowBackground()
        fun open(maker: Maker)
        fun link(url: String)
        fun finishGuide(manual: Boolean)
    }

    private val maker = Maker.current
    private val manual = maker.manual.isNotEmpty()
    private val steps = StepList(context, colors)

    init {
        val body = if (maker.label != 0) context.getString(R.string.keep_running_body_maker, context.getString(maker.label)) else context.getString(R.string.keep_running_body)
        header(context.getText(R.string.keep_running), body)
        if (maker.readable) steps.step(context.getText(R.string.keep_running_first))
        maker.manual.forEach { steps.step(context.getText(it)) }
        detail.addView(steps, linear(MATCH_PARENT, WRAP_CONTENT))
        detail.addView(Link(context, colors, R.string.guide_link) { actions.link(maker.killUrl) }, linear(WRAP_CONTENT, WRAP_CONTENT, top = dp(12) - (dp(48) - dp(20)) / 2))
        when {
            maker.readable && !allowed() -> actions(R.string.keep_running_allow) { actions.allowBackground() }
            manual -> actions(openButton(), doneButton())
            else -> actions(button(Kind.Filled, R.string.done) { actions.finishGuide(manual = false) }, null)
        }
    }

    fun returned() {
        if (!allowed()) return
        if (manual) swapActions(openButton(), doneButton()) else actions.finishGuide(manual = false)
    }

    private fun allowed() = ComaApp.engine.readiness.isMet(Requirement.Battery)

    private fun openButton() = button(Kind.Filled, maker.open) { actions.open(maker) }

    private fun doneButton() = button(Kind.Text, R.string.done) { actions.finishGuide(manual = true) }

    private fun button(kind: Kind, label: Int, onClick: () -> Unit) = ActionButton(context, colors, kind, ActionButton.Size.Medium).apply {
        setText(label)
        setOnClickListener { onClick() }
    }
}
