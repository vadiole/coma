package vadiole.brick.ui.common

import android.content.Context
import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import android.text.BidiFormatter
import android.text.TextDirectionHeuristics
import android.text.format.DateFormat
import vadiole.brick.R
import java.time.Instant
import java.time.ZoneId
import java.util.Date
import java.util.Locale

fun ltr(text: String): String = BidiFormatter.getInstance().unicodeWrap(text, TextDirectionHeuristics.LTR)

fun formatTime(context: Context, wall: Long): String = ltr(DateFormat.getTimeFormat(context).format(Date(wall)))

fun isLaterDay(wall: Long, now: Long = System.currentTimeMillis()): Boolean {
    val zone = ZoneId.systemDefault()
    return Instant.ofEpochMilli(wall).atZone(zone).toLocalDate().isAfter(Instant.ofEpochMilli(now).atZone(zone).toLocalDate())
}

fun formatEnd(context: Context, wall: Long, now: Long = System.currentTimeMillis()): String {
    val time = DateFormat.getTimeFormat(context).format(Date(wall))
    return ltr(if (isLaterDay(wall, now)) context.getString(R.string.time_tomorrow, time) else time)
}

fun formatAt(context: Context, wall: Long, at: Int, tomorrow: Int, now: Long = System.currentTimeMillis()): String =
    context.getString(if (isLaterDay(wall, now)) tomorrow else at, formatEnd(context, wall, now))

fun formatDuration(context: Context, ms: Long): String {
    val totalMinutes = (ms / 60_000L).toInt()
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    val text = when {
        ms < 60_000L -> context.getString(R.string.duration_seconds, ((ms + 999) / 1000).toInt())
        hours == 0 -> context.getString(R.string.duration_minutes, minutes)
        minutes == 0 -> context.getString(R.string.duration_hours, hours)
        else -> context.getString(R.string.duration_hours_minutes, hours, minutes)
    }
    return ltr(text)
}

fun formatMinutes(context: Context, minutes: Int): String = formatDuration(context, minutes * 60_000L)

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
    return MeasureFormat.getInstance(locale, MeasureFormat.FormatWidth.WIDE).formatMeasures(*parts.toTypedArray())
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

fun countdownPattern(ms: Long): String {
    val hours = ((ms + 999) / 1000) / 3600
    val digits = when {
        hours >= 10 -> "88:88:88"
        hours >= 1 -> "8:88:88"
        else -> "88:88"
    }
    return ltr(digits.map { if (it == '8') String.format(Locale.getDefault(), "%d", 8) else it.toString() }.joinToString(""))
}
