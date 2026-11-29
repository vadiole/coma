package vadiole.brick.ui.common

import android.content.Context
import vadiole.brick.R
import vadiole.brick.session.EndReason

object Copy {
    private fun appName(context: Context): String = context.getString(R.string.app_name)

    fun endCause(context: Context, reason: EndReason): String = when (reason) {
        EndReason.Fault, EndReason.Time -> context.getString(R.string.end_fault, appName(context))
        EndReason.ScreenLock -> context.getString(R.string.end_screen_lock)
        EndReason.Admin -> context.getString(R.string.end_admin)
        EndReason.Notifications -> context.getString(R.string.end_notifications)
        EndReason.Restricted -> context.getString(R.string.end_restricted)
        EndReason.Stopped -> context.getString(R.string.end_stopped, appName(context))
        EndReason.Early -> context.getString(R.string.end_early)
    }
}
