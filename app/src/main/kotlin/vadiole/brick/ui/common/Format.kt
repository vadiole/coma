package vadiole.brick.ui.common

import android.content.Context
import android.text.BidiFormatter
import android.text.TextDirectionHeuristics
import android.text.format.DateFormat
import vadiole.brick.R
import java.time.Instant
import java.time.ZoneId
import java.util.Date

fun formatTime(context: Context, wall: Long): String = DateFormat.getTimeFormat(context).format(Date(wall))

fun isLaterDay(wall: Long, now: Long = System.currentTimeMillis()): Boolean {
    val zone = ZoneId.systemDefault()
    return Instant.ofEpochMilli(wall).atZone(zone).toLocalDate().isAfter(Instant.ofEpochMilli(now).atZone(zone).toLocalDate())
}

fun formatEnd(context: Context, wall: Long, now: Long = System.currentTimeMillis()): String {
    val time = formatTime(context, wall)
    val text = if (isLaterDay(wall, now)) context.getString(R.string.time_tomorrow, time) else time
    return BidiFormatter.getInstance().unicodeWrap(text, TextDirectionHeuristics.LTR)
}

fun formatDuration(context: Context, ms: Long): String {
    val totalMinutes = (ms / 60_000L).toInt()
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        ms < 60_000L -> context.getString(R.string.duration_seconds, ((ms + 999) / 1000).toInt())
        hours == 0 -> context.getString(R.string.duration_minutes, minutes)
        minutes == 0 -> context.getString(R.string.duration_hours, hours)
        else -> context.getString(R.string.duration_hours_minutes, hours, minutes)
    }
}

fun formatSpan(context: Context, ms: Long): String {
    val totalSeconds = ((ms + 999) / 1000).toInt()
    val hours = totalSeconds / 3600
    val minutes = totalSeconds / 60 % 60
    val seconds = totalSeconds % 60
    val parts = ArrayList<String>(3)
    val res = context.resources
    if (hours > 0) parts += res.getQuantityString(R.plurals.span_hours, hours, hours)
    if (minutes > 0) parts += res.getQuantityString(R.plurals.span_minutes, minutes, minutes)
    if (seconds > 0 || parts.isEmpty()) parts += res.getQuantityString(R.plurals.span_seconds, seconds, seconds)
    return parts.joinToString(" ")
}

fun formatCountdown(ms: Long): String {
    val totalSeconds = ((ms + 999) / 1000).coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = totalSeconds / 60 % 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(java.util.Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(java.util.Locale.getDefault(), "%d:%02d", minutes, seconds)
    }
}
