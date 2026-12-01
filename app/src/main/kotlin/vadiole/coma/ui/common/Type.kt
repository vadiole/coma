package vadiole.coma.ui.common

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Resources
import android.graphics.Typeface
import android.os.Build
import android.text.SpannableString
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.TextView
import kotlin.math.roundToInt

class TextStyle(val size: Float, val line: Float, val tracking: Float, val weight: Int, val brand: Boolean, val tabular: Boolean = false) {
    fun emphasized() = TextStyle(size, line, tracking, if (weight >= 500) 700 else 500, brand, tabular)

    fun tabular() = TextStyle(size, line, tracking, weight, brand, true)

    fun typeface(): Typeface = Typeface.create(if (brand) Type.brand else Type.plain, weight, false)
}

// https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/tokens/TypeScaleTokens.kt
object Type {
    val hero = TextStyle(88f, 88f, -1.76f, 400, true, true)
    val displayLarge = TextStyle(57f, 64f, -0.25f, 400, true)
    val displayMedium = TextStyle(45f, 52f, 0f, 400, true)
    val displaySmall = TextStyle(36f, 44f, 0f, 400, true)
    val headlineLarge = TextStyle(32f, 40f, 0f, 400, true)
    val headlineMedium = TextStyle(28f, 36f, 0f, 400, true)
    val headlineSmall = TextStyle(24f, 32f, 0f, 400, true)
    val titleLarge = TextStyle(22f, 28f, 0f, 400, true)
    val titleMedium = TextStyle(16f, 24f, 0.15f, 500, false)
    val titleSmall = TextStyle(14f, 20f, 0.1f, 500, false)
    val bodyLarge = TextStyle(16f, 24f, 0.5f, 400, false)
    val bodyMedium = TextStyle(14f, 20f, 0.25f, 400, false)
    val bodySmall = TextStyle(12f, 16f, 0.4f, 400, false)
    val labelLarge = TextStyle(14f, 20f, 0.1f, 500, false)
    val labelMedium = TextStyle(12f, 16f, 0.5f, 500, false)
    val labelSmall = TextStyle(11f, 16f, 0.5f, 500, false)

    private var brandOrNull: Typeface? = null
    private var plainOrNull: Typeface? = null

    val brand: Typeface
        get() = brandOrNull ?: system("config_headlineFontFamily").also { brandOrNull = it }

    val plain: Typeface
        get() = plainOrNull ?: system("config_bodyFontFamily").also { plainOrNull = it }

    @SuppressLint("DiscouragedApi")
    private fun system(name: String): Typeface {
        val resources = Resources.getSystem()
        val id = resources.getIdentifier(name, "string", "android")
        val family = if (id != 0) resources.getString(id) else ""
        return if (family.isEmpty()) Typeface.DEFAULT else Typeface.create(family, Typeface.NORMAL)
    }
}

fun TextView.style(style: TextStyle) {
    includeFontPadding = false
    typeface = style.typeface()
    setTextSize(TypedValue.COMPLEX_UNIT_SP, style.size)
    letterSpacing = style.tracking / style.size
    fontFeatureSettings = if (style.tabular) "tnum" else null
    textAlignment = View.TEXT_ALIGNMENT_VIEW_START
    val line = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        setLineHeight(TypedValue.COMPLEX_UNIT_SP, style.line)
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, style.line, resources.displayMetrics)
    } else {
        val pixels = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, style.line, resources.displayMetrics)
        lineHeight = pixels.roundToInt()
        pixels
    }
    val metrics = paint.fontMetricsInt
    val padding = (line.roundToInt() - (metrics.descent - metrics.ascent)) / 2
    if (padding > 0) {
        firstBaselineToTopHeight = -metrics.ascent + padding
        lastBaselineToBottomHeight = metrics.descent + padding
    }
}

fun text(context: Context, style: TextStyle, color: Int, resource: Int = 0) = TextView(context).apply {
    style(style)
    setTextColor(color)
    if (resource != 0) setText(resource)
}

fun iconText(context: Context, style: TextStyle, color: Int, icon: Int, resource: Int) = text(context, style, color, resource).apply {
    val size = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, style.line, resources.displayMetrics).roundToInt()
    val drawable = context.getDrawable(icon)?.mutate()
    drawable?.setTint(color)
    drawable?.setBounds(0, 0, size, size)
    setCompoundDrawablesRelative(drawable, null, null, null)
    compoundDrawablePadding = context.dp(8)
    gravity = Gravity.CENTER_VERTICAL
}

fun Context.withBold(resource: Int, argument: String, color: Int? = null): CharSequence {
    val template = getString(resource)
    val token = if ("%1\$s" in template) "%1\$s" else "%s"
    val at = template.indexOf(token)
    if (at < 0) return template
    val result = SpannableString(template.replace(token, argument))
    result.setSpan(boldSpan(), at, at + argument.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    if (color != null) result.setSpan(ForegroundColorSpan(color), at, at + argument.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    return result
}

fun CharSequence.applyBold(color: Int): CharSequence {
    if (this !is Spanned) return this
    val result = SpannableStringBuilder(this)
    for (span in result.getSpans(0, result.length, StyleSpan::class.java)) {
        if (span.style and Typeface.BOLD == 0) continue
        val start = result.getSpanStart(span)
        val end = result.getSpanEnd(span)
        result.removeSpan(span)
        result.setSpan(boldSpan(), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        result.setSpan(ForegroundColorSpan(color), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }
    return result
}

fun boldSpan() = TypefaceSpan(Typeface.create(Type.plain, BOLD, false))

private const val BOLD = 600
