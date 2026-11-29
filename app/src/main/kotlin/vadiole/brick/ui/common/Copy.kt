package vadiole.brick.ui.common

import android.content.Context
import vadiole.brick.R
import vadiole.brick.session.EndReason

object Copy {
    fun endCause(context: Context, reason: EndReason): String = when (reason) {
        EndReason.Fault, EndReason.Time -> context.getString(R.string.end_fault)
        EndReason.ScreenLock -> context.getString(R.string.end_screen_lock)
        EndReason.Admin -> context.getString(R.string.card_admin_body)
        EndReason.Notifications -> context.getString(R.string.end_notifications)
        EndReason.Restricted -> context.getString(R.string.end_restricted)
        EndReason.Stopped -> context.getString(R.string.card_stopped_body)
        EndReason.Early -> context.getString(R.string.ended_early)
    }
}
