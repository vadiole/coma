package vadiole.brick.session

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import vadiole.brick.BrickApp
import vadiole.brick.R
import vadiole.brick.ui.common.formatEnd

class AdminReceiver : DeviceAdminReceiver() {
    override fun onDisableRequested(context: Context, intent: Intent): CharSequence? {
        val state = BrickApp.engine.state() as? LockState.Active ?: return null
        return context.getString(R.string.admin_disable_warning, formatEnd(context, state.endAt))
    }

    override fun onDisabled(context: Context, intent: Intent) {
        BrickApp.engine.end(EndReason.Admin)
    }
}
