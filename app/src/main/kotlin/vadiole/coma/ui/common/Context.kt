package vadiole.coma.ui.common

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import vadiole.coma.R
import kotlin.math.roundToInt

internal fun Context.dp(value: Float): Float = value * resources.displayMetrics.density

internal fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

internal fun Context.copy(text: String) {
    getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name), text))
}
