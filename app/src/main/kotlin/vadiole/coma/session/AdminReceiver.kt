package vadiole.coma.session

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import vadiole.coma.ComaApp
import vadiole.coma.R
import vadiole.coma.ui.common.formatEnd

class AdminReceiver : DeviceAdminReceiver() {
    override fun onDisableRequested(context: Context, intent: Intent): CharSequence? {
        val state = ComaApp.engine.state() as? LockState.Active ?: return null
        return context.getString(R.string.admin_disable_warning, formatEnd(context, state.endAt))
    }

    override fun onDisabled(context: Context, intent: Intent) {
        ComaApp.engine.onAdminDisabled()
    }
}
