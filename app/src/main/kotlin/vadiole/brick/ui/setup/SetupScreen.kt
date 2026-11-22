package vadiole.brick.ui.setup

import android.content.Context
import android.widget.Button
import vadiole.brick.R
import vadiole.brick.ui.common.Page

class SetupScreen(context: Context, needsAdmin: Boolean, onContinue: () -> Unit) : Page(context) {
    init {
        add(
            text(R.string.app_name),
            text(R.string.setup_what),
            text(R.string.setup_pause),
            text(R.string.setup_permission_title),
            text(R.string.setup_permission),
            text(R.string.setup_notifications_title),
            text(R.string.setup_notifications),
            Button(context).apply {
                setText(if (needsAdmin) R.string.setup_continue else R.string.allow_notifications)
                setOnClickListener { onContinue() }
            },
        )
    }
}
