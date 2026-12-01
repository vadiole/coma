package vadiole.coma.ui.common

import android.app.Activity
import android.app.ActivityManager
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.WindowInsetsController

@Suppress("DEPRECATION")
fun Activity.edgeToEdge(colors: Colors) {
    window.setDecorFitsSystemWindows(false)
    window.statusBarColor = Color.TRANSPARENT
    window.navigationBarColor = Color.TRANSPARENT
    window.isNavigationBarContrastEnforced = false
    window.isStatusBarContrastEnforced = false
    windowColors(colors)
}

fun Activity.windowColors(colors: Colors) {
    window.setBackgroundDrawable(ColorDrawable(colors.surface))
    val mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
    window.decorView.windowInsetsController?.setSystemBarsAppearance(if (colors.dark) 0 else mask, mask)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        setTaskDescription(ActivityManager.TaskDescription.Builder().setBackgroundColor(colors.surface).build())
    }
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
