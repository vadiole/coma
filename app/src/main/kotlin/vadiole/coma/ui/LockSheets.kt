package vadiole.coma.ui

import android.content.Context
import android.widget.Button
import vadiole.coma.R
import vadiole.coma.session.Pause
import vadiole.coma.session.Presets
import vadiole.coma.ui.common.ActionButton
import vadiole.coma.ui.common.ClickLabel
import vadiole.coma.ui.common.Colors
import vadiole.coma.ui.common.HoldButton
import vadiole.coma.ui.common.Sheet
import vadiole.coma.ui.common.formatEnd
import vadiole.coma.ui.common.say
import vadiole.coma.ui.common.sayDuration
import vadiole.coma.ui.common.spokenDuration

class PauseSheet(context: Context, colors: Colors, pause: Pause.Available, endAt: Long, endsLock: Boolean, onHold: () -> Unit) :
    Sheet(context, colors, R.string.emergency_pause) {
    val hold = HoldButton(context, colors, context.getString(R.string.lock_hold_to_pause), { context.getString(R.string.lock_hold_counting, it) }) { onHold() }

    init {
        val after = pause.leftAfter
        val extra = when {
            pause.nextAt != null && pause.left == null -> context.getString(R.string.lock_pause_next, formatEnd(context, pause.nextAt))
            after == 0 -> context.getString(R.string.lock_pause_last)
            after != null -> context.resources.getQuantityString(R.plurals.lock_pauses_after, after, after)
            else -> null
        }
        val body = if (endsLock) {
            context.getString(R.string.lock_pause_body_end, formatEnd(context, endAt))
        } else {
            context.say(R.string.lock_pause_body, sayDuration(context, pause.pauseMs), formatEnd(context, endAt))
        }
        header(context.getText(R.string.emergency_pause), if (extra == null || endsLock) body else context.say(R.string.lock_pause_body_two, body, extra))
        hold.accessibilityDelegate = ClickLabel(
            Button::class.java.name,
            context.getString(R.string.lock_hold_action, spokenDuration(context, pause.pauseMs), spokenDuration(context, Presets.HOLD_MS)),
        )
        val keep = ActionButton(context, colors, ActionButton.Kind.Text, ActionButton.Size.Medium, R.string.keep_locked)
        keep.setOnClickListener { dismiss() }
        actions(hold, keep)
    }
}

class EndEarlySheet(context: Context, colors: Colors, private val waitMs: Long, endsAt: Long, private val endAt: Long, onEnd: () -> Unit) :
    Sheet(context, colors, R.string.lock_end_title) {
    private var shownEnd = formatEnd(context, endsAt)

    private fun body() = context.say(R.string.lock_end_body, shownEnd, sayDuration(context, waitMs), formatEnd(context, endAt))

    fun update(endsAt: Long) {
        val end = formatEnd(context, endsAt)
        if (end == shownEnd) return
        shownEnd = end
        paragraph(0, body())
    }

    init {
        header(context.getText(R.string.lock_end_title), body())
        val end = HoldButton(context, colors, context.say(R.string.lock_hold_to_end, sayDuration(context, waitMs)), { context.getString(R.string.lock_hold_end_counting, it) }) { onEnd() }
        end.accessibilityDelegate = ClickLabel(
            Button::class.java.name,
            context.getString(R.string.lock_hold_end_action, spokenDuration(context, waitMs), spokenDuration(context, Presets.HOLD_MS)),
        )
        val keep = ActionButton(context, colors, ActionButton.Kind.Text, ActionButton.Size.Medium, R.string.keep_locked)
        keep.setOnClickListener { dismiss() }
        actions(end, keep)
    }
}
