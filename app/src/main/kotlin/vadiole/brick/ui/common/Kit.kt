package vadiole.brick.ui.common

import android.animation.ValueAnimator
import android.graphics.Typeface
import android.graphics.text.LineBreakConfig
import android.os.Build
import android.view.View
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import android.text.StaticLayout
import android.widget.TextView
import kotlin.math.ceil
import kotlin.math.roundToInt

private val PHRASES: LineBreakConfig? by lazy(LazyThreadSafetyMode.NONE) {
    if (Build.VERSION.SDK_INT >= 33) LineBreakConfig.Builder().setLineBreakWordStyle(LineBreakConfig.LINE_BREAK_WORD_STYLE_PHRASE).build() else null
}

internal fun TextView.phrased() = apply { if (Build.VERSION.SDK_INT >= 33) lineBreakWordStyle = LineBreakConfig.LINE_BREAK_WORD_STYLE_PHRASE }

internal fun StaticLayout.Builder.phrased(): StaticLayout.Builder = apply { if (Build.VERSION.SDK_INT >= 33) PHRASES?.let(::setLineBreakConfig) }

internal val animatorsEnabled: Boolean
    get() = ValueAnimator.areAnimatorsEnabled()

internal val animatorDurationScale: Float
    get() = when {
        Build.VERSION.SDK_INT >= 33 -> ValueAnimator.getDurationScale()
        ValueAnimator.areAnimatorsEnabled() -> 1f
        else -> 0f
    }

internal val fontMedium: Typeface = Typeface.create(Typeface.DEFAULT, 500, false)

internal val fontSemibold: Typeface = Typeface.create(Typeface.DEFAULT, 600, false)

internal const val TEXT_HERO = 88f
internal const val TEXT_DURATION = 88f
internal const val TEXT_TITLE = 28f
internal const val TEXT_HEADLINE = 22f
internal const val TEXT_BODY = 17f
internal const val TEXT_CONTROL = 15f
internal const val TEXT_SECONDARY = 13f
internal const val DISABLED_ALPHA = 0.6f
internal const val CARD_RADIUS = 20f
internal const val CONTENT_WIDTH = 600f
internal const val MAX_FONT_SCALE = 1.3f

internal fun View.cappedSp(value: Float): Float = minOf(sp(value), dp(value * MAX_FONT_SCALE))

internal fun View.centreContent(widthMeasureSpec: Int) {
    val side = maxOf(0, (View.MeasureSpec.getSize(widthMeasureSpec) - px(CONTENT_WIDTH)) / 2)
    if (paddingLeft != side) setPadding(side, paddingTop, side, paddingBottom)
}

internal fun View.fadeEnabled(enabled: Boolean) {
    val target = if (enabled) 1f else DISABLED_ALPHA
    animate().cancel()
    if (isLaidOut && isShown && animatorsEnabled) animate().alpha(target).setDuration(180L).start() else alpha = target
}

internal fun View.readingTime(millis: Long, controls: Boolean = false): Long {
    val flags = AccessibilityManager.FLAG_CONTENT_TEXT or if (controls) AccessibilityManager.FLAG_CONTENT_CONTROLS else 0
    val manager = context.getSystemService(AccessibilityManager::class.java) ?: return millis
    return manager.getRecommendedTimeoutMillis(millis.toInt(), flags).toLong()
}

internal fun View.px(value: Float): Int = ceil(dp(value)).toInt()

internal fun View.hairline(): Int = maxOf(1, dp(0.5f).roundToInt())

internal val View.isRtl: Boolean
    get() = layoutDirection == View.LAYOUT_DIRECTION_RTL

internal fun withAlpha(color: Int, alpha: Int): Int = color and 0xFFFFFF or (alpha.coerceIn(0, 255) shl 24)

internal fun blend(from: Int, to: Int, t: Float): Int {
    val f = t.coerceIn(0f, 1f)
    val a = channel(from ushr 24, to ushr 24, f)
    val r = channel(from shr 16 and 0xFF, to shr 16 and 0xFF, f)
    val g = channel(from shr 8 and 0xFF, to shr 8 and 0xFF, f)
    val b = channel(from and 0xFF, to and 0xFF, f)
    return a shl 24 or (r shl 16) or (g shl 8) or b
}

private fun channel(from: Int, to: Int, t: Float) = (from + (to - from) * t).roundToInt()

internal fun AccessibilityNodeInfo.setCheckedCompat(checked: Boolean) {
    isCheckable = true
    if (Build.VERSION.SDK_INT >= 36) {
        this.checked = if (checked) AccessibilityNodeInfo.CHECKED_STATE_TRUE else AccessibilityNodeInfo.CHECKED_STATE_FALSE
    } else {
        @Suppress("DEPRECATION")
        isChecked = checked
    }
}
