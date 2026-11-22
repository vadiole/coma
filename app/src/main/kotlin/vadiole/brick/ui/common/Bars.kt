package vadiole.brick.ui.common

import android.app.Activity
import android.graphics.Color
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
