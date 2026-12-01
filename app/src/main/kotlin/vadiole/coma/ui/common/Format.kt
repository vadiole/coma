package vadiole.coma.ui.common

import android.content.Context
import android.icu.text.MeasureFormat
import android.icu.text.NumberFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import android.text.SpannableString
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextUtils
import android.text.format.DateFormat
import android.text.style.RelativeSizeSpan
import android.text.style.TtsSpan
import vadiole.coma.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale

fun ltr(text: String): String = "\u2066$text\u2069"

fun isTomorrow(wall: Long, now: Long = System.currentTimeMillis()): Boolean {
    if (wall - now <= TOMORROW_AFTER_MS) return false
    val zone = ZoneId.systemDefault()
    return Instant.ofEpochMilli(wall).atZone(zone).toLocalDate().isAfter(Instant.ofEpochMilli(now).atZone(zone).toLocalDate())
}

private const val TOMORROW_AFTER_MS = 12 * 60 * 60_000L

fun formatEnd(context: Context, wall: Long, now: Long = System.currentTimeMillis()): String {
    val time = formatTime(context, wall)
    return if (isTomorrow(wall, now)) context.getString(R.string.time_tomorrow, time) else time
}

fun formatTime(context: Context, wall: Long): String = ltr(DateFormat.getTimeFormat(context).format(Date(wall)).replace(' ', '\u00A0'))

fun formatDuration(context: Context, ms: Long): String {
    val totalMinutes = (ms / 60_000L).toInt()
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    val text = when {
        ms < 60_000L -> context.getString(R.string.duration_seconds, ((ms + 999) / 1000).toInt())
        hours == 0 -> context.getString(R.string.duration_minutes, minutes)
        minutes == 0 -> context.getString(R.string.duration_hours, grouped(context, hours))
        else -> context.getString(R.string.duration_hours_minutes, grouped(context, hours), minutes)
    }
    return ltr(text)
}

private fun grouped(context: Context, number: Int): String =
    NumberFormat.getIntegerInstance(context.resources.configuration.locales[0] ?: Locale.getDefault()).format(number.toLong())

fun formatTimeOfDay(context: Context, minuteOfDay: Int): String =
    formatTime(context, LocalDate.now().atTime(minuteOfDay / 60, minuteOfDay % 60).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())

fun units(text: String, ratio: Float): CharSequence {
    val spannable = SpannableString(text)
    var index = 0
    while (index < text.length) {
        val digit = Character.isDigit(text[index])
        var end = index
        if (digit) {
            while (end < text.length && (Character.isDigit(text[end]) || text[end] == ':' || text[end] == ',' || text[end] == '.')) end++
        } else {
            while (end < text.length && !Character.isDigit(text[end])) end++
            if (text.substring(index, end).isNotBlank()) spannable.setSpan(RelativeSizeSpan(ratio), index, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        index = maxOf(end, index + 1)
    }
    return spannable
}

fun sayDuration(context: Context, ms: Long): CharSequence {
    val shown = if (ms < 60_000L) ms else ms / 60_000L * 60_000L
    return SpannableString(formatDuration(context, ms)).apply {
        setSpan(TtsSpan.TextBuilder(spokenDuration(context, shown)).build(), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }
}

fun sayMinutes(context: Context, minutes: Int): CharSequence = sayDuration(context, minutes * 60_000L)

fun Context.say(res: Int, vararg args: Any): CharSequence {
    val text = getString(res, *args.map { if (it is CharSequence) it.toString() else it }.toTypedArray())
    val out = SpannableStringBuilder(text)
    for (arg in args) {
        if (arg !is Spanned) continue
        val at = text.indexOf(arg.toString())
        if (at >= 0) TextUtils.copySpansFrom(arg, 0, arg.length, null, out, at)
    }
    return out
}

fun spokenDuration(context: Context, ms: Long): String {
    val totalSeconds = ((ms + 999) / 1000).toInt()
    val hours = totalSeconds / 3600
    val minutes = totalSeconds / 60 % 60
    val seconds = totalSeconds % 60
    val parts = ArrayList<Measure>(3)
    if (hours > 0) parts += Measure(hours, MeasureUnit.HOUR)
    if (minutes > 0) parts += Measure(minutes, MeasureUnit.MINUTE)
    if (seconds > 0 || parts.isEmpty()) parts += Measure(seconds, MeasureUnit.SECOND)
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    return measureFormat(locale).formatMeasures(*parts.toTypedArray())
}

@Volatile
private var measureCache: Pair<Locale, MeasureFormat>? = null

private fun measureFormat(locale: Locale): MeasureFormat {
    measureCache?.takeIf { it.first == locale }?.let { return it.second }
    return MeasureFormat.getInstance(locale, MeasureFormat.FormatWidth.WIDE).also { measureCache = locale to it }
}

fun formatCountdown(ms: Long): String {
    val totalSeconds = ((ms + 999) / 1000).coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = totalSeconds / 60 % 60
    val seconds = totalSeconds % 60
    val text = if (hours > 0) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
    }
    return ltr(text)
}
