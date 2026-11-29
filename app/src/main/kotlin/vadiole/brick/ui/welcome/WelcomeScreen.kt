package vadiole.brick.ui.welcome

import android.content.Context
import android.graphics.text.LineBreaker
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.LinearLayout
import vadiole.brick.R
import vadiole.brick.Tuning
import vadiole.brick.ui.common.say
import vadiole.brick.ui.common.sayDuration
import vadiole.brick.ui.kit.ActionButton
import vadiole.brick.ui.kit.Badge
import vadiole.brick.ui.kit.Colors
import vadiole.brick.ui.kit.Cookie
import vadiole.brick.ui.kit.Scaffold
import vadiole.brick.ui.kit.Screen
import vadiole.brick.ui.kit.Type
import vadiole.brick.ui.kit.dp
import vadiole.brick.ui.kit.linear
import vadiole.brick.ui.kit.text

class WelcomeScreen(context: Context, colors: Colors, onPrimary: () -> Unit) : Screen(context, colors, R.string.app_name) {
    init {
        val page = Scaffold(context, colors)
        val uses = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        }
        listOf(R.drawable.ic_work to Cookie.Nine, R.drawable.ic_restaurant to Cookie.Clover, R.drawable.ic_bedtime to Cookie.Scallop).forEachIndexed { index, (icon, cookie) ->
            val badge = Badge(context, icon, colors.primaryContainer, colors.onPrimaryContainer, cookie, glyphSize = 32)
            uses.addView(badge, linear(dp(BADGE), dp(BADGE), start = if (index == 0) 0 else dp(12)))
        }
        page.column.addView(uses, linear(top = dp(80)))
        val title = text(context, Type.displaySmall.emphasized(), colors.onSurface, R.string.welcome_title).apply {
            isAccessibilityHeading = true
            breakStrategy = LineBreaker.BREAK_STRATEGY_BALANCED
        }
        page.column.addView(title, linear(top = dp(24)))
        page.column.addView(text(context, Type.bodyLarge, colors.onSurfaceVariant, R.string.welcome_body_1), linear(top = dp(12)))
        val second = text(context, Type.bodyLarge, colors.onSurfaceVariant).apply {
            text = context.say(R.string.welcome_body_2, sayDuration(context, Tuning.EARLY_WAIT_MS))
        }
        page.column.addView(second, linear(top = dp(12), bottom = dp(8)))
        val primary = ActionButton(context, colors, ActionButton.Kind.Filled, ActionButton.Size.Medium, R.string.welcome_action)
        primary.setOnClickListener { onPrimary() }
        page.actions.add(primary)
        addView(page, MATCH_PARENT, MATCH_PARENT)
    }

    private companion object {
        const val BADGE = 72
    }
}
