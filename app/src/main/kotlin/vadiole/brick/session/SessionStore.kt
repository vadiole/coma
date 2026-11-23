package vadiole.brick.session

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log

@SuppressLint("ApplySharedPref")
class SessionStore(context: Context) {
    fun interface Listener {
        fun onSessionChanged()
    }

    private val storage = context.createDeviceProtectedStorageContext()
    private val prefs = storage.getSharedPreferences("session", Context.MODE_PRIVATE)
    private val settings = storage.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val widgets = storage.getSharedPreferences("widgets", Context.MODE_PRIVATE)
    private val listeners = LinkedHashSet<Listener>()

    var lastDurationMs: Long
        get() = settings.getLong(KEY_DURATION, 15 * 60_000L)
        set(value) {
            settings.edit().putLong(KEY_DURATION, value).apply()
        }

    var lastPreset: Preset
        get() = Presets.find(settings.getString(KEY_PRESET, null)) ?: Presets.default
        set(value) {
            settings.edit().putString(KEY_PRESET, value.id).apply()
        }

    var adminWasActive: Boolean
        get() = settings.getBoolean(KEY_ADMIN_WAS_ACTIVE, false)
        set(value) {
            if (value != adminWasActive) settings.edit().putBoolean(KEY_ADMIN_WAS_ACTIVE, value).apply()
        }

    var notificationsAsked: Boolean
        get() = settings.getBoolean(KEY_NOTIFICATIONS_ASKED, false)
        set(value) {
            settings.edit().putBoolean(KEY_NOTIFICATIONS_ASKED, value).apply()
        }

    fun crashes(bootCount: Int): List<Long> {
        if (settings.getInt(KEY_CRASH_BOOT, -1) != bootCount) return emptyList()
        return settings.getString(KEY_CRASHES, null)?.split(',')?.mapNotNull(String::toLongOrNull).orEmpty()
    }

    var skipped: Set<String>
        get() = settings.getStringSet(KEY_SKIPPED, null).orEmpty().toSet()
        set(value) {
            settings.edit().putStringSet(KEY_SKIPPED, value).apply()
        }

    var revived: Set<String>
        get() = settings.getStringSet(KEY_REVIVED, null).orEmpty().toSet()
        set(value) {
            settings.edit().putStringSet(KEY_REVIVED, value).apply()
        }

    var interruptions: List<Interruption>
        get() = Interruptions.decode(settings.getString(KEY_INTERRUPTIONS, null))
        set(value) {
            settings.edit().putString(KEY_INTERRUPTIONS, Interruptions.encode(value)).commit()
        }

    var exitsSeenUntil: Long
        get() = settings.getLong(KEY_EXITS_SEEN, 0L)
        set(value) {
            settings.edit().putLong(KEY_EXITS_SEEN, value).commit()
        }

    var tileAdded: Boolean
        get() = settings.getBoolean(KEY_TILE_ADDED, false)
        set(value) {
            if (value != tileAdded) settings.edit().putBoolean(KEY_TILE_ADDED, value).apply()
        }

    var finishedSeen: Long
        get() = settings.getLong(KEY_FINISHED_SEEN, 0L)
        set(value) {
            settings.edit().putLong(KEY_FINISHED_SEEN, value).apply()
        }

    var noticePosted: Long
        get() = settings.getLong(KEY_NOTICE_POSTED, 0L)
        set(value) {
            settings.edit().putLong(KEY_NOTICE_POSTED, value).commit()
        }

    var demotedLock: Long
        get() = settings.getLong(KEY_DEMOTED_LOCK, 0L)
        set(value) {
            settings.edit().putLong(KEY_DEMOTED_LOCK, value).apply()
        }

    var widgetPreview: String?
        get() = settings.getString(KEY_WIDGET_PREVIEW, null)
        set(value) {
            settings.edit().putString(KEY_WIDGET_PREVIEW, value).apply()
        }

    fun widgetKey(id: Int): String? = widgets.getString(id.toString(), null)

    fun setWidgetKey(id: Int, key: String?) {
        widgets.edit().putString(id.toString(), key).apply()
    }

    fun recordCrash(bootCount: Int, elapsed: Long) {
        val times = CrashGuard.record(crashes(bootCount), elapsed)
        settings.edit().putInt(KEY_CRASH_BOOT, bootCount).putString(KEY_CRASHES, times.joinToString(",")).commit()
    }

    fun clearCrashes() {
        settings.edit().remove(KEY_CRASHES).remove(KEY_CRASH_BOOT).commit()
    }

    fun read(): Session? {
        if (!prefs.contains(KEY_END_WALL)) return null
        val session = try {
            Session(
                presetId = prefs.getString(KEY_PRESET, null)!!,
                durationMs = prefs.getLong(KEY_DURATION, 0),
                endWall = prefs.getLong(KEY_END_WALL, 0),
                startEndWall = prefs.getLong(KEY_START_END_WALL, prefs.getLong(KEY_END_WALL, 0)),
                endElapsed = prefs.getLong(KEY_END_ELAPSED, 0),
                bootCount = prefs.getInt(KEY_BOOT_COUNT, -1),
                remaining = prefs.getLong(KEY_REMAINING, 0),
                usedPauses = prefs.getInt(KEY_USED_PAUSES, 0),
                lastHold = prefs.getLong(KEY_LAST_HOLD, Session.NONE),
                reservedAt = prefs.getLong(KEY_RESERVED_AT, Session.NONE),
                pauseEnd = prefs.getLong(KEY_PAUSE_END, Session.NONE),
                trustEnd = prefs.getLong(KEY_TRUST_END, Session.NONE),
                trustFrom = prefs.getLong(KEY_TRUST_FROM, Session.NONE),
                networkEnd = prefs.getLong(KEY_NETWORK_END, Session.NONE),
            )
        } catch (e: RuntimeException) {
            Log.e(TAG, "unreadable session", e)
            null
        }
        if (session == null || !session.isValid) {
            Log.e(TAG, "corrupt session, ending it: $session")
            end(EndReason.Fault, System.currentTimeMillis(), notify = false)
            return null
        }
        return session
    }

    fun finished(): LockState.Finished? {
        if (!prefs.contains(KEY_ENDED_AT)) return null
        val reason = EndReason.entries.getOrNull(prefs.getInt(KEY_ENDED_REASON, -1)) ?: EndReason.Fault
        val endedAt = prefs.getLong(KEY_ENDED_AT, 0)
        return LockState.Finished(endedAt, reason, prefs.getLong(KEY_PLANNED_END, endedAt))
    }

    fun write(session: Session, notify: Boolean) {
        prefs.edit()
            .clear()
            .putString(KEY_PRESET, session.presetId)
            .putLong(KEY_DURATION, session.durationMs)
            .putLong(KEY_END_WALL, session.endWall)
            .putLong(KEY_START_END_WALL, session.startEndWall)
            .putLong(KEY_END_ELAPSED, session.endElapsed)
            .putInt(KEY_BOOT_COUNT, session.bootCount)
            .putLong(KEY_REMAINING, session.remaining)
            .putInt(KEY_USED_PAUSES, session.usedPauses)
            .putLong(KEY_LAST_HOLD, session.lastHold)
            .putLong(KEY_RESERVED_AT, session.reservedAt)
            .putLong(KEY_PAUSE_END, session.pauseEnd)
            .putLong(KEY_TRUST_END, session.trustEnd)
            .putLong(KEY_TRUST_FROM, session.trustFrom)
            .putLong(KEY_NETWORK_END, session.networkEnd)
            .commit()
        if (notify) notifyListeners()
    }

    fun end(reason: EndReason, endedAt: Long, notify: Boolean = true, plannedEnd: Long = endedAt) {
        prefs.edit()
            .clear()
            .putLong(KEY_ENDED_AT, endedAt)
            .putInt(KEY_ENDED_REASON, reason.ordinal)
            .putLong(KEY_PLANNED_END, maxOf(plannedEnd, endedAt))
            .commit()
        if (notify) notifyListeners()
    }

    fun addListener(listener: Listener) {
        listeners += listener
    }

    fun removeListener(listener: Listener) {
        listeners -= listener
    }

    private fun notifyListeners() = listeners.toList().forEach { it.onSessionChanged() }

    private companion object {
        const val TAG = "SessionStore"
        const val KEY_PRESET = "preset"
        const val KEY_END_WALL = "end_wall"
        const val KEY_START_END_WALL = "start_end_wall"
        const val KEY_END_ELAPSED = "end_elapsed"
        const val KEY_BOOT_COUNT = "boot_count"
        const val KEY_REMAINING = "remaining"
        const val KEY_USED_PAUSES = "used_pauses"
        const val KEY_LAST_HOLD = "last_hold"
        const val KEY_RESERVED_AT = "reserved_at"
        const val KEY_PAUSE_END = "pause_end"
        const val KEY_TRUST_END = "trust_end"
        const val KEY_TRUST_FROM = "trust_from"
        const val KEY_NETWORK_END = "network_end"
        const val KEY_ENDED_AT = "ended_at"
        const val KEY_ENDED_REASON = "ended_reason"
        const val KEY_PLANNED_END = "planned_end"
        const val KEY_FINISHED_SEEN = "finished_seen"
        const val KEY_NOTICE_POSTED = "notice_posted"
        const val KEY_DEMOTED_LOCK = "demoted_lock"
        const val KEY_WIDGET_PREVIEW = "widget_preview"
        const val KEY_DURATION = "duration"
        const val KEY_NOTIFICATIONS_ASKED = "notifications_asked"
        const val KEY_ADMIN_WAS_ACTIVE = "admin_was_active"
        const val KEY_CRASHES = "crashes"
        const val KEY_CRASH_BOOT = "crash_boot"
        const val KEY_TILE_ADDED = "tile_added"
        const val KEY_SKIPPED = "skipped"
        const val KEY_REVIVED = "revived"
        const val KEY_INTERRUPTIONS = "interruptions"
        const val KEY_EXITS_SEEN = "exits_seen"
    }
}
