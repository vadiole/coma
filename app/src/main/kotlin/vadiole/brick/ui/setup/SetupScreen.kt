package vadiole.brick.ui.setup

import android.content.Context
import android.graphics.text.LineBreaker
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import vadiole.brick.R
import vadiole.brick.session.Requirement
import vadiole.brick.ui.common.say
import vadiole.brick.ui.common.sayMinutes
import vadiole.brick.ui.kit.ActionButton
import vadiole.brick.ui.kit.Badge
import vadiole.brick.ui.kit.Colors
import vadiole.brick.ui.kit.IconButton
import vadiole.brick.ui.kit.Link
import vadiole.brick.ui.kit.Scaffold
import vadiole.brick.ui.kit.Screen
import vadiole.brick.ui.kit.StepList
import vadiole.brick.ui.kit.TopBar
import vadiole.brick.ui.kit.Type
import vadiole.brick.ui.kit.bolded
import vadiole.brick.ui.kit.dp
import vadiole.brick.ui.kit.linear
import vadiole.brick.ui.kit.text

class SetupScreen(
    context: Context,
    colors: Colors,
    val requirement: Requirement,
    count: CharSequence?,
    minutes: Int,
    onBack: () -> Unit,
    onPrimary: () -> Unit,
    onSkip: () -> Unit,
    onLink: (String) -> Unit,
) : Screen(context, colors, title(requirement)) {
    init {
        val maker = Maker.current
        val back = IconButton(context, colors, R.drawable.ic_arrow_back, R.string.kit_back, IconButton.Variant.Surface)
        back.setOnClickListener { onBack() }
        val bar = TopBar(context, colors, navigation = back, action = count?.let { TopBar.count(context, colors, it) })
        val page = Scaffold(context, colors, bar)
        val badge = Badge(context, icon(requirement), colors.primaryContainer, colors.onPrimaryContainer, glyphSize = 32).apply {
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        page.column.addView(badge, linear(dp(72), dp(72), top = dp(16)))
        val heading = if (requirement == Requirement.Admin) {
            context.say(R.string.step_admin_title, sayMinutes(context, minutes))
        } else {
            context.getString(title(requirement))
        }
        val title = text(context, Type.headlineLarge.emphasized(), colors.onSurface).apply {
            text = heading
            isAccessibilityHeading = true
            breakStrategy = LineBreaker.BREAK_STRATEGY_BALANCED
        }
        page.column.addView(title, linear(top = dp(24)))
        for (paragraph in paragraphs(requirement)) {
            val line = text(context, Type.bodyLarge, colors.onSurfaceVariant).apply { text = context.getText(paragraph).bolded(colors.onSurface) }
            page.column.addView(line, linear(top = dp(12)))
        }
        val steps = when (requirement) {
            Requirement.LockScreenNotifications -> listOf(maker.lockScreen)
            Requirement.Background -> maker.restricted
            else -> emptyList()
        }
        if (steps.isNotEmpty()) {
            val list = StepList(context, colors)
            steps.forEach { list.step(context.getText(it)) }
            page.column.addView(list, linear(top = dp(12), bottom = dp(8)))
        }
        if (requirement == Requirement.Background) {
            page.column.addView(Link(context, colors, R.string.guide_link) { onLink(maker.killUrl) }, linear(WRAP_CONTENT, WRAP_CONTENT))
        }
        val primary = ActionButton(context, colors, ActionButton.Kind.Filled, ActionButton.Size.Medium, action(requirement))
        primary.setOnClickListener { onPrimary() }
        val skip = ActionButton(context, colors, ActionButton.Kind.Text, ActionButton.Size.Medium, R.string.kit_not_now)
        skip.setOnClickListener { onSkip() }
        page.actions.add(primary)
        page.actions.add(skip)
        addView(page, MATCH_PARENT, MATCH_PARENT)
    }

    private companion object {
        fun title(requirement: Requirement) = when (requirement) {
            Requirement.ScreenLock -> R.string.step_screen_lock_title
            Requirement.Admin -> R.string.step_admin_action
            Requirement.Notifications -> R.string.step_notifications_title
            Requirement.LockScreenNotifications -> R.string.step_lock_screen_title
            else -> R.string.keep_running
        }

        fun icon(requirement: Requirement) = when (requirement) {
            Requirement.ScreenLock -> R.drawable.ic_password
            Requirement.Admin -> R.drawable.ic_lock
            Requirement.Notifications -> R.drawable.ic_notifications
            Requirement.LockScreenNotifications -> R.drawable.ic_screen_lock_portrait
            else -> R.drawable.ic_battery_alert
        }

        fun paragraphs(requirement: Requirement) = when (requirement) {
            Requirement.ScreenLock -> listOf(R.string.step_screen_lock_body)
            Requirement.Admin -> listOf(R.string.step_admin_body_1, R.string.step_admin_body_2)
            Requirement.Notifications -> listOf(R.string.step_notifications_body_1, R.string.step_notifications_body_2)
            Requirement.LockScreenNotifications -> listOf(R.string.step_lock_screen_body)
            else -> listOf(R.string.step_background_body)
        }

        fun action(requirement: Requirement) = when (requirement) {
            Requirement.ScreenLock -> R.string.step_screen_lock_action
            Requirement.Admin -> R.string.step_admin_action
            Requirement.Notifications -> R.string.step_notifications_action
            Requirement.LockScreenNotifications -> R.string.step_lock_screen_action
            else -> R.string.step_background_action
        }
    }
}
