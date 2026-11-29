package vadiole.brick.widget

import android.content.Context
import android.icu.text.SimpleDateFormat
import android.text.format.DateFormat
import android.text.format.DateUtils
import vadiole.brick.BrickApp
import vadiole.brick.IdleWidget
import vadiole.brick.R
import vadiole.brick.Tuning
import vadiole.brick.session.LockState
import vadiole.brick.ui.common.Copy
import vadiole.brick.ui.common.formatAt
import vadiole.brick.ui.common.formatDuration
import vadiole.brick.ui.common.isLaterDay
import vadiole.brick.ui.common.spokenDuration
import java.time.ZoneId
import java.util.Date
import java.util.Locale

data class WidgetFace(
    val kind: Kind,
    val caption: String? = null,
    val compactCaption: String? = caption,
    val spokenCaption: String? = null,
    val hero: String = "",
    val period: String? = null,
    val zone: String? = null,
    val heroTarget: Long = 0L,
    val widest: String = "",
    val line: String? = null,
    val lineTarget: Long = 0L,
    val glyph: Boolean = false,
    val captionGlyph: Boolean = false,
    val rowGlyph: Boolean = false,
    val opensLock: Boolean = false,
    val refreshAt: Long = 0L,
) {
    enum class Kind { Centre, Text, Clock, Timer }

    val hasLine: Boolean get() = line != null

    companion object {
        const val ENDED_MS = 60 * 60_000L

        fun of(context: Context, now: Long = System.currentTimeMillis()): WidgetFace {
            val engine = BrickApp.engine
            return when (val state = engine.state()) {
                is LockState.Locked -> locked(context, state.endAt, now)
                is LockState.Reserved -> WidgetFace(
                    kind = Kind.Text,
                    caption = context.getString(R.string.widget_waiting),
                    compactCaption = context.getString(R.string.widget_waiting_compact),
                    hero = elapsed(state.pauseMs),
                    widest = digits(elapsed(state.pauseMs)),
                    line = formatAt(context, state.endAt, R.string.lock_ends_at, R.string.lock_ends_at_tomorrow, now),
                    opensLock = true,
                )
                is LockState.Paused -> WidgetFace(
                    kind = Kind.Timer,
                    caption = context.getString(if (state.endsLock) R.string.widget_paused_end else R.string.widget_paused),
                    heroTarget = state.pauseEndAt,
                    widest = digits(elapsed(state.pauseLeftMs)),
                    line = formatAt(context, if (state.endsLock) state.endAt else state.pauseEndAt, R.string.widget_at, R.string.widget_at_tomorrow, now),
                    opensLock = true,
                )
                is LockState.EndingEarly -> WidgetFace(
                    kind = Kind.Timer,
                    caption = context.getString(R.string.widget_ending),
                    heroTarget = state.endsEarlyAt,
                    widest = digits(elapsed(state.waitLeftMs)),
                    line = formatAt(context, state.endsEarlyAt, R.string.widget_at, R.string.widget_at_tomorrow, now),
                    opensLock = true,
                )
                is LockState.Finished -> finished(context, state, now) ?: idle(context, now)
                LockState.Idle -> idle(context, now)
            }
        }

        private fun locked(context: Context, endAt: Long, now: Long): WidgetFace {
            val (time, period) = timeParts(context, endAt)
            return WidgetFace(
                kind = Kind.Text,
                caption = context.getString(if (isLaterDay(endAt, now)) R.string.widget_locked_tomorrow else R.string.widget_locked),
                hero = time,
                period = period,
                widest = digits(time),
                line = context.getString(R.string.widget_left),
                lineTarget = endAt,
                opensLock = true,
            )
        }

        private fun finished(context: Context, state: LockState.Finished, now: Long): WidgetFace? {
            val until = state.plannedEnd + ENDED_MS
            if (now >= until || BrickApp.engine.store.finishedSeen == state.endedAt) return null
            val (time, period) = timeParts(context, state.endedAt)
            return WidgetFace(
                kind = Kind.Text,
                caption = context.getString(if (state.early) R.string.widget_ended_early else R.string.widget_ended),
                compactCaption = context.getString(if (state.early) R.string.widget_ended_early_compact else R.string.widget_ended_compact),
                hero = time,
                period = period,
                widest = digits(time),
                line = if (state.early) Copy.endCause(context, state.reason) else null,
                refreshAt = until,
            )
        }

        fun idle(context: Context, now: Long = System.currentTimeMillis(), preview: Boolean = false): WidgetFace {
            val engine = BrickApp.engine
            val name = context.getString(R.string.app_name)
            if (!preview && !engine.canStart) return WidgetFace(kind = Kind.Centre, hero = context.getString(R.string.widget_setup, name), glyph = true)
            val store = engine.store
            val durationMs = store.lastDurationMs.coerceIn(60_000L, 24 * 60 * 60_000L)
            val allowance = Copy.allowance(context, store.lastPreset, durationMs)
            val duration = formatDuration(context, durationMs)
            return when (Tuning.IDLE_WIDGET) {
                IdleWidget.Name -> WidgetFace(kind = Kind.Centre, hero = name, glyph = true, rowGlyph = true)
                IdleWidget.Duration -> WidgetFace(
                    kind = Kind.Text,
                    hero = duration,
                    widest = digits(duration),
                    line = allowance,
                    captionGlyph = true,
                )
                IdleWidget.Clock -> {
                    val zone = ZoneId.systemDefault()
                    val tomorrow = IdleClock.isTomorrow(now, durationMs, zone)
                    val caption = if (tomorrow) R.string.widget_idle_tomorrow else R.string.widget_idle
                    WidgetFace(
                        kind = Kind.Clock,
                        caption = context.getString(caption, duration),
                        compactCaption = context.getString(R.string.widget_idle_compact, duration),
                        spokenCaption = context.getString(caption, spokenDuration(context, durationMs)),
                        zone = IdleClock.zoneId(now, durationMs, zone),
                        widest = widestClock(context),
                        period = if (DateFormat.is24HourFormat(context)) null else "",
                        line = allowance,
                        glyph = true,
                        refreshAt = if (preview) 0L else IdleClock.nextRefresh(now, durationMs, zone),
                    )
                }
            }
        }

        private fun elapsed(ms: Long): String = DateUtils.formatElapsedTime((ms + 999) / 1000)

        private fun digits(text: String): String = text.replace(Regex("\\p{Nd}"), "8")

        private fun locale(context: Context): Locale = context.resources.configuration.locales[0] ?: Locale.getDefault()

        fun clockPatterns(context: Context): Pair<String, String> {
            val locale = locale(context)
            val h24 = DateFormat.getBestDateTimePattern(locale, "Hm")
            val h12 = DateFormat.getBestDateTimePattern(locale, "hm").replace(Regex("[\\s\\u00A0\\u202F]*a[\\s\\u00A0\\u202F]*"), "").trim()
            return h24 to h12
        }

        private fun widestClock(context: Context): String {
            val sample = java.time.LocalDate.now().atTime(22, 58).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            return digits(timeParts(context, sample).first)
        }

        fun timeParts(context: Context, wall: Long): Pair<String, String?> {
            val (h24, h12) = clockPatterns(context)
            val is24 = DateFormat.is24HourFormat(context)
            val locale = locale(context)
            val time = SimpleDateFormat(if (is24) h24 else h12, locale).format(Date(wall))
            val period = if (is24) null else SimpleDateFormat("a", locale).format(Date(wall))
            return time to period
        }
    }
}
