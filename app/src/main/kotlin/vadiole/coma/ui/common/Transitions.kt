package vadiole.coma.ui.common

import android.app.Activity
import android.os.Build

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
