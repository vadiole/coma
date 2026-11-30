package vadiole.coma.ui.settings

import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import vadiole.coma.ComaApp
import vadiole.coma.BuildConfig
import vadiole.coma.R
import vadiole.coma.ui.kit.Colors
import vadiole.coma.ui.kit.IconButton
import vadiole.coma.ui.kit.ListGroup
import vadiole.coma.ui.kit.ListRow
import vadiole.coma.ui.kit.Scaffold
import vadiole.coma.ui.kit.Screen
import vadiole.coma.ui.kit.TopBar
import vadiole.coma.ui.kit.Type
import vadiole.coma.ui.kit.dp
import vadiole.coma.ui.kit.linear
import vadiole.coma.ui.kit.linked
import vadiole.coma.ui.kit.text

class SettingsScreen(context: Context, colors: Colors, private val actions: Actions) : Screen(context, colors, R.string.settings_title) {
    interface Actions {
        fun back()
        fun fullScreenTimer(on: Boolean)
        fun uninstall()
        fun visit(url: String)
        fun feedback()
    }

    private val engine get() = ComaApp.engine
    private lateinit var strict: ListRow
    private lateinit var overlay: ListRow

    init {
        val back = IconButton(context, colors, R.drawable.ic_arrow_back, R.string.kit_back, IconButton.Variant.Surface)
        back.setOnClickListener { actions.back() }
        val page = Scaffold(context, colors, TopBar(context, colors, R.string.settings_title, back), fill = true)
        val toggles = ListGroup(context, colors)
        strict = toggles.row(context.getString(R.string.settings_strict), context.getString(R.string.settings_strict_sub), trailing = ListRow.Trailing.Switch) {
            engine.setStrict(!engine.strict)
            refresh()
        }
        overlay = toggles.row(context.getString(R.string.settings_overlay), context.getString(R.string.settings_overlay_sub), trailing = ListRow.Trailing.Switch) {
            val on = !overlay.checked
            overlay.checked = on
            actions.fullScreenTimer(on)
        }
        page.column.addView(toggles, linear(top = dp(8)))
        val remove = ListGroup(context, colors)
        remove.row(context.getString(R.string.settings_uninstall), context.getString(R.string.settings_uninstall_sub), trailing = ListRow.Trailing.External) { actions.uninstall() }
        page.column.addView(remove, linear(top = dp(16)))
        val links = ListGroup(context, colors)
        links.row(context.getString(R.string.settings_privacy), trailing = ListRow.Trailing.External) { actions.visit(PRIVACY_URL) }
        links.row(context.getString(R.string.settings_rate), trailing = ListRow.Trailing.External) { actions.visit(PLAY_URL) }
        links.row(context.getString(R.string.settings_feedback), trailing = ListRow.Trailing.External) { actions.feedback() }
        page.column.addView(links, linear(top = dp(16)))
        page.column.addView(View(context), linear(height = 0, weight = 1f))
        val author = context.getString(R.string.settings_author)
        val footer = text(context, Type.bodyMedium, colors.onSurfaceVariant).apply {
            gravity = Gravity.CENTER
            textAlignment = TEXT_ALIGNMENT_CENTER
            linked(context.getString(R.string.settings_footer, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE, "%1\$s"), author, colors.primary) { actions.visit(AUTHOR_URL) }
        }
        page.column.addView(footer, linear(top = dp(16), bottom = dp(24)))
        addView(page, MATCH_PARENT, MATCH_PARENT)
    }

    override fun refresh() {
        strict.checked = engine.strict
        overlay.checked = engine.fullScreenTimer
    }

    companion object {
        const val PRIVACY_URL = "https://vadiole.me/coma/privacy-policy"
        const val PLAY_URL = "https://play.google.com/store/apps/details?id=vadiole.coma"
        const val AUTHOR_URL = "https://vadiole.me"
        const val EMAIL = "coma@vadiole.me"
    }
}
