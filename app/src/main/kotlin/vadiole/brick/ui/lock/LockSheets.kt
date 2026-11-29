package vadiole.brick.ui.lock

import android.content.Context
import android.widget.Button
import vadiole.brick.R
import vadiole.brick.session.Pause
import vadiole.brick.session.Presets
import vadiole.brick.ui.common.formatEnd
import vadiole.brick.ui.common.say
import vadiole.brick.ui.common.sayDuration
import vadiole.brick.ui.common.spokenDuration
import vadiole.brick.ui.kit.ActionButton
import vadiole.brick.ui.kit.ClickLabel
import vadiole.brick.ui.kit.Colors
import vadiole.brick.ui.kit.HoldButton
import vadiole.brick.ui.kit.Sheet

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

class EndEarlySheet(context: Context, colors: Colors, waitMs: Long, endsAt: Long, endAt: Long, onEnd: () -> Unit) :
    Sheet(context, colors, R.string.lock_end_title) {
    init {
        header(
            context.getText(R.string.lock_end_title),
            context.say(R.string.lock_end_body, formatEnd(context, endsAt), sayDuration(context, waitMs), formatEnd(context, endAt)),
        )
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
