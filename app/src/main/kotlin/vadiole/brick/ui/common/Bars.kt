package vadiole.brick.ui.common

import android.app.Activity
import android.app.ActivityOptions
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.view.WindowInsetsController

@Suppress("DEPRECATION")
fun Activity.edgeToEdge() {
    window.setDecorFitsSystemWindows(false)
    window.statusBarColor = Color.TRANSPARENT
    window.navigationBarColor = Color.TRANSPARENT
    window.isNavigationBarContrastEnforced = false
    window.isStatusBarContrastEnforced = false
}

fun Activity.lightBars(light: Boolean) {
    val mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
    window.insetsController?.setSystemBarsAppearance(if (light) mask else 0, mask)
}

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
