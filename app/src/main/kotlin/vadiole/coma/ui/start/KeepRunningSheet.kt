package vadiole.coma.ui.start

import android.content.Context
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import vadiole.coma.ComaApp
import vadiole.coma.R
import vadiole.coma.session.Requirement
import vadiole.coma.ui.kit.ActionButton
import vadiole.coma.ui.kit.ActionButton.Kind
import vadiole.coma.ui.kit.Colors
import vadiole.coma.ui.kit.Link
import vadiole.coma.ui.kit.Sheet
import vadiole.coma.ui.kit.StepList
import vadiole.coma.ui.kit.dp
import vadiole.coma.ui.kit.linear
import vadiole.coma.ui.kit.swap
import vadiole.coma.ui.setup.Maker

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
    private var built = false

    init {
        val body = if (maker.label != 0) context.getString(R.string.keep_running_body_maker, context.getString(maker.label)) else context.getString(R.string.keep_running_body)
        header(context.getText(R.string.keep_running), body)
        if (maker.readable) steps.step(context.getText(R.string.keep_running_first))
        maker.manual.forEach { steps.step(context.getText(it)) }
        detail.addView(steps, linear(MATCH_PARENT, WRAP_CONTENT))
        detail.addView(Link(context, colors, R.string.guide_link) { actions.link(maker.killUrl) }, linear(WRAP_CONTENT, WRAP_CONTENT, top = dp(12) - (dp(48) - dp(20)) / 2))
    }

    override fun refresh() {
        if (built) return
        built = true
        if (maker.readable) {
            actions(button(Kind.Filled, R.string.keep_running_allow) { actions.allowBackground() }, button(Kind.Text, R.string.kit_not_now) { dismiss() })
        } else {
            actions(openButton(), doneButton())
        }
    }

    fun returned() {
        if (manual) swapActions(openButton(), doneButton()) else if (ComaApp.engine.readiness.isMet(Requirement.Battery)) actions.finishGuide(manual = false)
    }

    private fun openButton() = button(Kind.Filled, maker.open) { actions.open(maker) }

    private fun doneButton() = button(Kind.Text, R.string.done) { actions.finishGuide(manual = true) }

    private fun button(kind: Kind, label: Int, onClick: () -> Unit) = ActionButton(context, colors, kind, ActionButton.Size.Medium).apply {
        setText(label)
        setOnClickListener { onClick() }
    }
}
