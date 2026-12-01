package vadiole.coma.ui.common

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import vadiole.coma.R

enum class Maker(
    val slug: String,
    val label: Int,
    val lockScreen: Int,
    val restricted: List<Int>,
    val overlay: List<Int>,
    val manual: List<Int>,
    val readable: Boolean,
    val open: Int,
) {
    Pixel(
        "google",
        0,
        R.string.guide_lock_screen_pixel,
        listOf(R.string.guide_restricted_pixel),
        listOf(R.string.guide_overlay_find, R.string.guide_overlay_allow),
        emptyList(),
        readable = true,
        open = 0,
    ),
    Samsung(
        "samsung",
        R.string.maker_samsung,
        R.string.guide_lock_screen_samsung,
        listOf(R.string.guide_restricted_samsung, R.string.guide_never_sleeping_samsung),
        listOf(R.string.guide_overlay_samsung),
        listOf(R.string.guide_never_sleeping_samsung),
        readable = true,
        open = R.string.overlay_open,
    ),
    Xiaomi(
        "xiaomi",
        R.string.maker_xiaomi,
        R.string.guide_lock_screen_xiaomi,
        listOf(R.string.guide_autostart_xiaomi, R.string.guide_battery_xiaomi, R.string.guide_recents_xiaomi),
        listOf(R.string.guide_overlay_tap_xiaomi, R.string.guide_overlay_allow_xiaomi),
        listOf(R.string.guide_autostart_xiaomi, R.string.guide_battery_xiaomi, R.string.guide_recents_xiaomi),
        readable = false,
        open = R.string.step_background_action,
    ),
    ;

    val overlayTitle: Int get() = if (this == Samsung) R.string.overlay_title_samsung else R.string.overlay_title

    val killUrl: String get() = "https://dontkillmyapp.com/$slug"

    fun openIntent(context: Context): Intent = when (this) {
        Xiaomi -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
        else -> Intent(Settings.ACTION_SETTINGS)
    }

    companion object {
        var current: Maker = when (Build.MANUFACTURER.lowercase()) {
            "samsung" -> Samsung
            "xiaomi", "redmi", "poco" -> Xiaomi
            else -> Pixel
        }
    }
}
