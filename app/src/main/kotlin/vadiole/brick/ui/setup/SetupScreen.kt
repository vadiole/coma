package vadiole.brick.ui.setup

import android.content.Context
import android.view.Gravity
import vadiole.brick.R
import vadiole.brick.ui.common.Palette
import vadiole.brick.ui.common.PrimaryButton
import vadiole.brick.ui.common.Screen
import vadiole.brick.ui.common.SwapText
import vadiole.brick.ui.common.body
import vadiole.brick.ui.common.px
import vadiole.brick.ui.common.title

enum class SetupStep(val title: Int, val body: Int, val next: Int, val button: Int) {
    LockScreen(R.string.setup_lock_title, R.string.setup_lock_body, 0, R.string.setup_open_settings),
    Admin(R.string.setup_admin_title, R.string.setup_admin_body, R.string.setup_admin_next, R.string.setup_continue),
    AdminDeclined(R.string.setup_admin_title, R.string.setup_admin_declined, R.string.setup_admin_retry, R.string.setup_try_again),
    AdminOff(R.string.setup_admin_off_title, R.string.setup_admin_off_body, 0, R.string.setup_turn_on),
    Notifications(R.string.setup_notifications_title, R.string.setup_notifications_body, 0, R.string.setup_continue),
    NotificationsRetry(R.string.setup_notifications_title, R.string.setup_notifications_declined, 0, R.string.setup_continue),
    NotificationsDeclined(R.string.setup_notifications_title, R.string.setup_notifications_declined, 0, R.string.setup_open_settings),
    NotificationsHidden(R.string.setup_notifications_title, R.string.setup_notifications_hidden, 0, R.string.setup_open_settings),
    Background(R.string.setup_background_title, R.string.setup_background_body, 0, R.string.setup_open_settings),
}

class SetupScreen(context: Context, palette: Palette, private val onAction: (SetupStep) -> Unit) : Screen(context, palette, Gravity.TOP) {
    private val name = context.getString(R.string.app_name)
    private val heading = SwapText(context) { title(palette) }
    private val first = SwapText(context) { body(palette) }
    private val second = SwapText(context) { body(palette) }
    private val button = PrimaryButton(context, palette, "", fill = palette.accent, ink = palette.lightInk).apply {
        guarded = true
        setOnClickListener { step?.let(onAction) }
    }
    var step: SetupStep? = null
        private set

    init {
        topGap = px(40f)
        content.add(heading)
        content.add(first, top = 24)
        content.add(second, top = 16)
        bottom.add(button, top = 24)
    }

    override val title: CharSequence? get() = heading.text

    fun show(next: SetupStep) {
        val animate = step != null && step != next
        step = next
        heading.show(context.getString(next.title, name), animate)
        first.show(context.getString(next.body, name), animate)
        val more = if (next.next != 0) context.getString(next.next, name) else ""
        second.show(more, animate)
        second.visibility = if (more.isEmpty()) GONE else VISIBLE
        button.title = context.getString(next.button)
        accessibilityPaneTitle = heading.text
    }
}
