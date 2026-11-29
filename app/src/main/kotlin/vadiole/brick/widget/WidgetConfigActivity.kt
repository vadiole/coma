package vadiole.brick.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.TextView
import vadiole.brick.BrickApp
import vadiole.brick.R
import vadiole.brick.session.LockPlan
import vadiole.brick.ui.common.formatDuration
import vadiole.brick.ui.common.formatTime
import vadiole.brick.ui.common.say
import vadiole.brick.ui.common.sayDuration
import vadiole.brick.ui.common.spokenDuration
import vadiole.brick.ui.kit.ActionButton
import vadiole.brick.ui.kit.ButtonGroup
import vadiole.brick.ui.kit.Colors
import vadiole.brick.ui.kit.DurationRoller
import vadiole.brick.ui.kit.IconButton
import vadiole.brick.ui.kit.ListGroup
import vadiole.brick.ui.kit.ListRow
import vadiole.brick.ui.kit.Reveal
import vadiole.brick.ui.kit.Scaffold
import vadiole.brick.ui.kit.Screen
import vadiole.brick.ui.kit.TopBar
import vadiole.brick.ui.kit.Type
import vadiole.brick.ui.kit.dp
import vadiole.brick.ui.kit.edgeToEdge
import vadiole.brick.ui.kit.linear
import vadiole.brick.ui.kit.style
import java.time.LocalDate
import java.time.ZoneId

class WidgetConfigActivity : Activity() {
    private var id = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        setResult(RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        val colors = Colors.of(this)
        edgeToEdge(colors)
        val provider = AppWidgetManager.getInstance(this).getAppWidgetInfo(id)?.provider?.className
        val reconfigure = WidgetConfig.configured(this, id)
        val screen = if (provider == PresetsWidget::class.java.name) {
            PresetsConfig(this, colors, WidgetConfig.presets(this, id), reconfigure) { plans ->
                WidgetConfig.setPresets(this, id, plans)
                done()
            }
        } else {
            LockConfig(this, colors, WidgetConfig.lock(this, id), reconfigure) { plan ->
                WidgetConfig.setLock(this, id, plan)
                done()
            }
        }
        screen.back = { finish() }
        setContentView(screen)
    }

    private fun done() {
        BrickWidget.push(this, id)
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
        finish()
    }
}

abstract class ConfigScreen(context: Context, protected val colors: Colors, title: Int, reconfigure: Boolean) : Screen(context, colors, title) {
    var back: () -> Unit = {}
    protected val bar = TopBar(
        context,
        colors,
        title,
        navigation = IconButton(context, colors, R.drawable.ic_close, R.string.kit_close, IconButton.Variant.Surface).apply { setOnClickListener { back() } },
    )
    protected val page = Scaffold(context, colors, bar, scroll = true)
    protected val save = ActionButton(context, colors, ActionButton.Kind.Filled, ActionButton.Size.Medium, if (reconfigure) R.string.widget_config_save else R.string.widget_config_add)
    protected val value = TextView(context).apply {
        style(Type.displayMedium.tabular())
        setTextColor(colors.onSurface)
        gravity = Gravity.CENTER
        textAlignment = TEXT_ALIGNMENT_CENTER
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    protected val roller = DurationRoller(context, colors)
    protected val picker = android.widget.LinearLayout(context).apply {
        orientation = android.widget.LinearLayout.VERTICAL
        addView(value, linear(top = dp(24)))
        addView(roller, linear(top = dp(8)))
    }

    init {
        page.actions.add(save)
        addView(page, MATCH_PARENT, MATCH_PARENT)
    }

    protected fun section(text: Int): TextView = TextView(context).apply {
        style(Type.titleSmall)
        setTextColor(colors.primary)
        setText(text)
        setPaddingRelative(dp(16), dp(20), dp(16), dp(8))
    }

    protected fun describe(plan: LockPlan): String = when (plan) {
        is LockPlan.For -> formatDuration(context, plan.durationMs)
        is LockPlan.Until -> context.getString(R.string.until, wake(context, plan.minuteOfDay))
    }

    protected fun show(plan: LockPlan?) {
        when (plan) {
            is LockPlan.For -> {
                roller.setValue((plan.durationMs / 60_000L).toInt())
                value.text = sayDuration(context, plan.durationMs)
                roller.describe = { m -> spokenDuration(context, m * 60_000L) }
                roller.stopActionLabel = { m -> context.getString(R.string.roller_set_to, spokenDuration(context, m * 60_000L)) }
                roller.contentDescription = context.getString(R.string.duration)
            }
            is LockPlan.Until -> {
                roller.setValue(if (plan.minuteOfDay == 0) LockPlan.MINUTES_PER_DAY else plan.minuteOfDay)
                value.text = wake(context, plan.minuteOfDay)
                roller.describe = { m -> wake(context, m % LockPlan.MINUTES_PER_DAY) }
                roller.stopActionLabel = { m -> context.getString(R.string.roller_set_to, wake(context, m % LockPlan.MINUTES_PER_DAY)) }
                roller.contentDescription = context.getString(R.string.widget_config_until)
            }
            null -> Unit
        }
        roller.stateDescription = roller.describe?.invoke(roller.value)
    }

    protected fun planOf(until: Boolean, minutes: Int): LockPlan =
        if (until) LockPlan.Until(minutes % LockPlan.MINUTES_PER_DAY) else LockPlan.For(minutes * 60_000L)

    companion object {
        fun wake(context: Context, minuteOfDay: Int): String {
            val wall = LocalDate.now().atTime(minuteOfDay / 60, minuteOfDay % 60).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            return formatTime(context, wall)
        }
    }
}

class LockConfig(context: Context, colors: Colors, initial: LockPlan?, reconfigure: Boolean, onSave: (LockPlan?) -> Unit) :
    ConfigScreen(context, colors, R.string.widget_config_lock_title, reconfigure) {
    private var mode = when (initial) {
        null -> 0
        is LockPlan.For -> 1
        is LockPlan.Until -> 2
    }
    private var forPlan: LockPlan.For = (initial as? LockPlan.For) ?: LockPlan.For(BrickApp.engine.store.lastDurationMs.coerceIn(5 * 60_000L, 24 * 60 * 60_000L))
    private var untilPlan: LockPlan.Until = (initial as? LockPlan.Until) ?: LockPlan.Until(7 * 60)
    private val rows = ListGroup(context, colors)
    private val same: ListRow
    private val fixed: ListRow
    private val until: ListRow
    private val reveal = Reveal(context, picker, 0)

    init {
        val last = sayDuration(context, BrickApp.engine.store.lastDurationMs)
        same = rows.row(context.getString(R.string.widget_config_same), context.say(R.string.widget_config_same_sub, last), trailing = ListRow.Trailing.Check) { pick(0) }
        fixed = rows.row(context.getString(R.string.widget_config_for), value = "", trailing = ListRow.Trailing.Check) { pick(1) }
        until = rows.row(context.getString(R.string.widget_config_until), value = "", trailing = ListRow.Trailing.Check) { pick(2) }
        page.column.addView(section(R.string.widget_lock), linear())
        page.column.addView(rows, linear())
        page.column.addView(reveal, linear())
        roller.onValueChanged = { minutes ->
            if (mode == 1) forPlan = LockPlan.For(minutes * 60_000L)
            if (mode == 2) untilPlan = LockPlan.Until(minutes % LockPlan.MINUTES_PER_DAY)
            paint()
        }
        save.setOnClickListener {
            onSave(
                when (mode) {
                    1 -> forPlan
                    2 -> untilPlan
                    else -> null
                },
            )
        }
        show(current())
        reveal.show(mode != 0, animate = false)
        paint()
    }

    private fun current(): LockPlan? = when (mode) {
        1 -> forPlan
        2 -> untilPlan
        else -> null
    }

    private fun pick(index: Int) {
        if (mode == index) return
        mode = index
        show(current())
        reveal.show(mode != 0, animate = true)
        paint()
    }

    private fun paint() {
        same.checked = mode == 0
        fixed.checked = mode == 1
        until.checked = mode == 2
        fixed.value(sayDuration(context, forPlan.durationMs))
        until.value(wake(context, untilPlan.minuteOfDay))
        current()?.let {
            value.text = if (it is LockPlan.Until) wake(context, it.minuteOfDay) else sayDuration(context, (it as LockPlan.For).durationMs)
            roller.stateDescription = roller.describe?.invoke(roller.value)
        }
    }
}

class PresetsConfig(context: Context, colors: Colors, initial: List<LockPlan>, reconfigure: Boolean, onSave: (List<LockPlan>) -> Unit) :
    ConfigScreen(context, colors, R.string.widget_config_presets_title, reconfigure) {
    private val plans = initial.toMutableList()
    private var selected = 0
    private val rows = ListGroup(context, colors)
    private val items: List<ListRow>
    private val kind: ButtonGroup

    init {
        items = plans.indices.map { index -> rows.row(describe(plans[index]), trailing = ListRow.Trailing.Check) { select(index) } }
        kind = ButtonGroup(
            context,
            colors,
            listOf(context.getString(R.string.widget_config_for), context.getString(R.string.widget_config_until)),
            if (plans[0] is LockPlan.Until) 1 else 0,
        ) { index -> setKind(index == 1) }
        page.column.addView(section(R.string.widget_config_presets), linear())
        page.column.addView(rows, linear())
        page.column.addView(kind, linear(top = dp(24)))
        page.column.addView(picker, linear())
        roller.onValueChanged = { minutes ->
            plans[selected] = planOf(plans[selected] is LockPlan.Until, minutes)
            paint()
        }
        save.setOnClickListener { onSave(plans.toList()) }
        select(0)
    }

    private fun select(index: Int) {
        selected = index
        kind.select(if (plans[index] is LockPlan.Until) 1 else 0)
        show(plans[index])
        paint()
    }

    private fun setKind(until: Boolean) {
        val plan = plans[selected]
        if ((plan is LockPlan.Until) == until) return
        plans[selected] = if (until) LockPlan.Until(7 * 60) else LockPlan.For(60 * 60_000L)
        show(plans[selected])
        paint()
    }

    private fun paint() {
        items.forEachIndexed { index, row ->
            row.checked = index == selected
            row.title(describe(plans[index]))
        }
        val plan = plans[selected]
        value.text = if (plan is LockPlan.Until) wake(context, plan.minuteOfDay) else sayDuration(context, (plan as LockPlan.For).durationMs)
        roller.stateDescription = roller.describe?.invoke(roller.value)
    }
}
