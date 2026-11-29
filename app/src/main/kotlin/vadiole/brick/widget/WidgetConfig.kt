package vadiole.brick.widget

import android.content.Context
import android.content.SharedPreferences
import vadiole.brick.session.LockPlan

object WidgetConfig {
    private const val SAME = "same"
    private const val LOCK = "lock_"
    private const val PRESETS = "presets_"
    const val PRESET_COUNT = 4
    val defaultPresets: List<LockPlan> = listOf(
        LockPlan.For(30 * 60_000L),
        LockPlan.For(60 * 60_000L),
        LockPlan.For(2 * 60 * 60_000L),
        LockPlan.Until(7 * 60),
    )

    private fun prefs(context: Context): SharedPreferences =
        context.createDeviceProtectedStorageContext().getSharedPreferences("widget_config", Context.MODE_PRIVATE)

    fun lock(context: Context, id: Int): LockPlan? {
        val value = prefs(context).getString(LOCK + id, SAME)
        return if (value == SAME) null else LockPlan.decode(value)
    }

    fun setLock(context: Context, id: Int, plan: LockPlan?) {
        prefs(context).edit().putString(LOCK + id, plan?.encode() ?: SAME).apply()
    }

    fun presets(context: Context, id: Int): List<LockPlan> {
        val value = prefs(context).getString(PRESETS + id, null) ?: return defaultPresets
        val plans = value.split(',').mapNotNull { LockPlan.decode(it) }
        return if (plans.size == PRESET_COUNT) plans else defaultPresets
    }

    fun setPresets(context: Context, id: Int, plans: List<LockPlan>) {
        prefs(context).edit().putString(PRESETS + id, plans.joinToString(",") { it.encode() }).apply()
    }

    fun configured(context: Context, id: Int): Boolean = prefs(context).let { it.contains(LOCK + id) || it.contains(PRESETS + id) }

    fun key(context: Context, id: Int): String = "${prefs(context).getString(LOCK + id, SAME)}|${prefs(context).getString(PRESETS + id, null)}"

    fun remove(context: Context, ids: IntArray) {
        val editor = prefs(context).edit()
        ids.forEach { editor.remove(LOCK + it).remove(PRESETS + it) }
        editor.apply()
    }
}
