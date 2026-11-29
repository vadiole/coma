package vadiole.brick.session

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import vadiole.brick.BrickApp
import vadiole.brick.ui.LockActivity

class NotificationActions : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val engine = BrickApp.engine
        Log.i(TAG, "action ${intent.action}")
        when (intent.action) {
            ACTION_PAUSE -> {
                if (engine.state() !is LockState.Locked) return
                try {
                    context.startActivity(
                        Intent(context, LockActivity::class.java)
                            .putExtra(SessionNotification.EXTRA_PAUSE, true)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION),
                    )
                } catch (e: RuntimeException) {
                    Log.w(TAG, "lock screen launch refused", e)
                }
            }
            ACTION_LOCK -> engine.lockAgain()
            ACTION_UNLOCK -> engine.enforce(present = !engine.isKeyguardLocked)
        }
    }

    companion object {
        const val ACTION_PAUSE = "vadiole.brick.action.PAUSE"
        const val ACTION_LOCK = "vadiole.brick.action.LOCK"
        const val ACTION_UNLOCK = "vadiole.brick.action.UNLOCK"
        private const val TAG = "NotificationActions"
    }
}
