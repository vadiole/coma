package vadiole.brick.ui.common

import android.app.Activity
import android.app.ActivityOptions
import android.content.Intent
import android.os.Build

fun Activity.startCut(intent: Intent) {
    startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION), ActivityOptions.makeCustomAnimation(this, 0, 0).toBundle())
}

@Suppress("DEPRECATION")
fun Activity.finishWith(exit: Int = 0) {
    if (Build.VERSION.SDK_INT >= 34) {
        overrideActivityTransition(Activity.OVERRIDE_TRANSITION_CLOSE, 0, exit)
        finish()
    } else {
        finish()
        overridePendingTransition(0, exit)
    }
}
