package vadiole.brick.catalog

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.LinearLayout
import android.widget.TextView
import vadiole.brick.R
import vadiole.brick.ui.common.DurationRoller
import vadiole.brick.ui.kit.ActionButton
import vadiole.brick.ui.kit.Badge
import vadiole.brick.ui.kit.ButtonGroup
import vadiole.brick.ui.kit.Card
import vadiole.brick.ui.kit.Colors
import vadiole.brick.ui.kit.Cookie
import vadiole.brick.ui.kit.HoldButton
import vadiole.brick.ui.kit.Icon
import vadiole.brick.ui.kit.IconButton
import vadiole.brick.ui.kit.Link
import vadiole.brick.ui.kit.ListGroup
import vadiole.brick.ui.kit.ListRow
import vadiole.brick.ui.kit.RoundDrawable
import vadiole.brick.ui.kit.Scaffold
import vadiole.brick.ui.kit.Screen
import vadiole.brick.ui.kit.Sheet
import vadiole.brick.ui.kit.StepList
import vadiole.brick.ui.kit.TextStyle
import vadiole.brick.ui.kit.Toggle
import vadiole.brick.ui.kit.TopBar
import vadiole.brick.ui.kit.Type
import vadiole.brick.ui.kit.bolded
import vadiole.brick.ui.kit.linked
import vadiole.brick.ui.kit.text
import kotlin.math.roundToInt

private fun View.px(value: Int) = (value * resources.displayMetrics.density).roundToInt()

private fun params(width: Int = MATCH_PARENT, height: Int = WRAP_CONTENT, top: Int = 0, start: Int = 0, end: Int = 0, gravity: Int = -1) =
    LinearLayout.LayoutParams(width, height).apply {
        topMargin = top
        marginStart = start
        marginEnd = end
        this.gravity = gravity
    }

private fun View.pressedSample() = post { isPressed = true }

private fun ListGroup.switchRow(title: Int, sub: Int): ListRow {
    lateinit var row: ListRow
    row = row(context.getString(title), context.getString(sub), trailing = ListRow.Trailing.Switch) { row.checked = !row.checked }
    return row
}

private fun TopBar.detached() = apply { setOnApplyWindowInsetsListener { _, insets -> insets } }

private class Flow(context: Context, private val gap: Int) : ViewGroup(context) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        var x = 0
        var y = 0
        var line = 0
        for (index in 0 until childCount) {
            val child = getChildAt(index)
            val wide = child.layoutParams.width
            val tall = child.layoutParams.height
            child.measure(
                if (wide > 0) MeasureSpec.makeMeasureSpec(wide, MeasureSpec.EXACTLY) else MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST),
                if (tall > 0) MeasureSpec.makeMeasureSpec(tall, MeasureSpec.EXACTLY) else MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
            )
            if (x > 0 && x + child.measuredWidth > width) {
                x = 0
                y += line + gap
                line = 0
            }
            x += child.measuredWidth + gap
            line = maxOf(line, child.measuredHeight)
        }
        setMeasuredDimension(width, y + line)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val width = r - l
        val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
        var x = 0
        var y = 0
        var line = 0
        for (index in 0 until childCount) {
            val child = getChildAt(index)
            if (x > 0 && x + child.measuredWidth > width) {
                x = 0
                y += line + gap
                line = 0
            }
            val left = if (rtl) width - x - child.measuredWidth else x
            child.layout(left, y, left + child.measuredWidth, y + child.measuredHeight)
            x += child.measuredWidth + gap
            line = maxOf(line, child.measuredHeight)
        }
    }
}

class CatalogScreen(private val activity: CatalogActivity) : Screen(activity, activity.colors, R.string.catalog_title) {
    private val colors = activity.colors
    private val column: LinearLayout

    init {
        val scheme = IconButton(context, colors, R.drawable.ic_lock, R.string.catalog_lock_scheme)
        scheme.setOnClickListener { activity.switchScheme() }
        val back = IconButton(context, colors, R.drawable.ic_arrow_back, R.string.kit_back, IconButton.Variant.Surface)
        back.setOnClickListener { activity.finish() }
        val page = Scaffold(context, colors, TopBar(context, colors, R.string.catalog_title, back, scheme))
        column = page.column
        addView(page, MATCH_PARENT, MATCH_PARENT)
        roles()
        type()
        buttons()
        iconButtons()
        bars()
        lists()
        switches()
        group()
        cards()
        steps()
        hold()
        badges()
        roller()
        lock()
        navigation()
    }

    private fun section(title: Int) {
        column.addView(text(context, Type.titleSmall, colors.onSurfaceVariant, title), params(top = px(if (column.childCount == 0) 8 else 32)))
    }

    private fun add(view: View, top: Int = 8, params: LinearLayout.LayoutParams = params(top = px(top))) {
        column.addView(view, params)
    }

    private fun flow(vararg views: View, gap: Int = 8) = Flow(context, px(gap)).apply { views.forEach { addView(it) } }

    private fun roles() {
        section(R.string.catalog_colors)
        val names = resources.getStringArray(R.array.catalog_roles)
        val values = intArrayOf(
            colors.primary, colors.onPrimary, colors.primaryContainer, colors.onPrimaryContainer,
            colors.secondary, colors.onSecondary, colors.secondaryContainer, colors.onSecondaryContainer,
            colors.surface, colors.surfaceContainerLow, colors.surfaceContainer, colors.surfaceContainerHigh, colors.surfaceContainerHighest,
            colors.onSurface, colors.onSurfaceVariant, colors.outline, colors.outlineVariant,
            colors.error, colors.onError, colors.errorContainer, colors.onErrorContainer,
        )
        val grid = Flow(context, px(4))
        val width = (resources.displayMetrics.widthPixels - px(32) - px(8)) / 3
        names.forEachIndexed { index, name ->
            val value = values[index]
            val light = Color.luminance(value) > 0.4f
            val swatch = text(context, Type.labelSmall, if (light) Color.BLACK else Color.WHITE).apply {
                text = name
                maxLines = 2
                setPadding(px(8), px(6), px(8), px(6))
                minHeight = px(48)
                background = RoundDrawable(value, px(8).toFloat()).apply {
                    stroke = px(1).toFloat()
                    strokeColor = colors.outlineVariant
                }
            }
            grid.addView(swatch, ViewGroup.LayoutParams(width, WRAP_CONTENT))
        }
        add(grid)
    }

    private fun type() {
        section(R.string.catalog_type)
        val styles = listOf(
            Type.displaySmall, Type.headlineLarge, Type.headlineMedium, Type.headlineSmall, Type.titleLarge, Type.titleMedium,
            Type.titleSmall, Type.bodyLarge, Type.bodyMedium, Type.bodySmall, Type.labelLarge, Type.labelMedium, Type.labelSmall,
        )
        val names = resources.getStringArray(R.array.catalog_styles)
        styles.forEachIndexed { index, style -> sample(style, names[index]) }
        styles.take(5).forEachIndexed { index, style -> sample(style.emphasized(), names[index]) }
    }

    private fun sample(style: TextStyle, name: String) {
        add(text(context, style, colors.onSurface).apply { text = name }, top = 4)
    }

    private fun button(kind: ActionButton.Kind, size: ActionButton.Size, label: Int) = ActionButton(context, colors, kind, size, label)

    private fun kinds(size: ActionButton.Size, enabled: Boolean = true, pressed: Boolean = false): View {
        val labels = intArrayOf(R.string.catalog_filled, R.string.catalog_tonal, R.string.catalog_outlined, R.string.catalog_text)
        val views = ActionButton.Kind.entries.mapIndexed { index, kind ->
            button(kind, size, labels[index]).apply {
                isEnabled = enabled
                if (pressed) pressedSample()
            }
        }
        return flow(*views.toTypedArray())
    }

    private fun buttons() {
        section(R.string.catalog_buttons)
        add(button(ActionButton.Kind.Filled, ActionButton.Size.Medium, R.string.catalog_lock_for))
        add(button(ActionButton.Kind.Text, ActionButton.Size.Medium, R.string.kit_not_now))
        add(button(ActionButton.Kind.Tonal, ActionButton.Size.Medium, R.string.catalog_pause))
        add(button(ActionButton.Kind.Outlined, ActionButton.Size.Medium, R.string.catalog_choose))
        for (size in ActionButton.Size.entries.reversed()) add(kinds(size))
        section(R.string.catalog_buttons_disabled)
        add(kinds(ActionButton.Size.Medium, enabled = false))
        add(kinds(ActionButton.Size.Small, enabled = false))
        section(R.string.catalog_buttons_pressed)
        add(kinds(ActionButton.Size.Medium, pressed = true))
        add(kinds(ActionButton.Size.Small, pressed = true))
    }

    private fun iconButtons() {
        section(R.string.catalog_icon_buttons)
        fun row(enabled: Boolean, pressed: Boolean) = flow(
            *IconButton.Variant.entries.map { variant ->
                IconButton(context, colors, R.drawable.ic_settings, R.string.catalog_settings, variant).apply {
                    isEnabled = enabled
                    if (pressed) pressedSample()
                }
            }.toTypedArray(),
            gap = 4,
        )
        add(row(enabled = true, pressed = false))
        add(row(enabled = false, pressed = false))
        add(row(enabled = true, pressed = true))
    }

    private fun bars() {
        section(R.string.catalog_top_bars)
        val start = TopBar(context, colors, action = IconButton(context, colors, R.drawable.ic_settings, R.string.catalog_settings)).detached()
        start.title = context.getString(R.string.catalog_total)
        start.delta(context.getString(R.string.catalog_delta))
        add(start, params = params(top = px(8), start = -px(16), end = -px(16)))
        val setup = TopBar(
            context,
            colors,
            navigation = IconButton(context, colors, R.drawable.ic_arrow_back, R.string.kit_back, IconButton.Variant.Surface),
            action = TopBar.count(context, colors, context.getString(R.string.catalog_count)),
        ).detached()
        add(setup, params = params(top = px(8), start = -px(16), end = -px(16)))
        val settings = TopBar(
            context,
            colors,
            R.string.catalog_settings,
            IconButton(context, colors, R.drawable.ic_arrow_back, R.string.kit_back, IconButton.Variant.Surface),
        ).detached()
        settings.lift(true)
        add(settings, params = params(top = px(8), start = -px(16), end = -px(16)))
    }

    private fun lists() {
        section(R.string.catalog_lists)
        val toggles = ListGroup(context, colors)
        toggles.switchRow(R.string.catalog_strict, R.string.catalog_strict_sub)
        val overlay = toggles.switchRow(R.string.catalog_overlay, R.string.catalog_overlay_sub)
        overlay.checked = true
        add(toggles)
        val single = ListGroup(context, colors)
        single.row(context.getString(R.string.catalog_uninstall), context.getString(R.string.catalog_uninstall_sub), trailing = ListRow.Trailing.Chevron) {}
        add(single, top = 16)
        val links = ListGroup(context, colors)
        links.row(context.getString(R.string.catalog_version), value = context.getString(R.string.catalog_version_value))
        links.row(context.getString(R.string.catalog_privacy), trailing = ListRow.Trailing.External) {}
        links.row(context.getString(R.string.catalog_rate), trailing = ListRow.Trailing.External) {}.pressedSample()
        links.row(context.getString(R.string.catalog_feedback), trailing = ListRow.Trailing.External) {}
        add(links, top = 16)
        val details = ListGroup(context, colors)
        details.row(context.getString(R.string.catalog_until), lead = R.drawable.ic_schedule)
        details.row(context.getString(R.string.catalog_pause), context.getString(R.string.catalog_pause_rule), lead = R.drawable.ic_pause_circle)
        add(details, top = 16)
        val error = ListGroup(context, colors)
        error.row(context.getString(R.string.catalog_stopped_row), lead = R.drawable.ic_error, trailing = ListRow.Trailing.Chevron, error = true) {}
        add(error, top = 16)
    }

    private fun switches() {
        section(R.string.catalog_switches)
        val views = List(6) { index ->
            Toggle(context, colors).apply {
                checked = index % 2 == 1
                if (index in 2..3) pressedSample()
                if (index >= 4) isEnabled = false
            }
        }
        add(flow(*views.toTypedArray(), gap = 16))
    }

    private fun group() {
        section(R.string.catalog_group)
        val labels = listOf(R.string.catalog_level_any, R.string.catalog_level_hourly, R.string.catalog_level_three, R.string.catalog_level_none).map { context.getString(it) }
        add(ButtonGroup(context, colors, labels, 1) {})
        val pressed = ButtonGroup(context, colors, labels, 0) {}
        pressed.getChildAt(2).pressedSample()
        add(pressed)
    }

    private fun cards() {
        section(R.string.catalog_cards)
        val offer = Card(context, colors, Card.Kind.Tonal, context.getString(R.string.catalog_offer_title), context.getString(R.string.catalog_offer_body)) {}
        offer.action(ActionButton.Kind.Filled, R.string.catalog_turn_on) {}
        add(offer)
        val stopped = Card(context, colors, Card.Kind.Error, context.getString(R.string.catalog_stopped_title), context.getString(R.string.catalog_stopped_body))
        stopped.action(ActionButton.Kind.Filled, R.string.catalog_keep_running) {}
        stopped.action(ActionButton.Kind.Text, R.string.catalog_dismiss) {}
        add(stopped, top = 16)
    }

    private fun steps() {
        section(R.string.catalog_steps)
        val list = StepList(context, colors)
        list.step(context.getText(R.string.catalog_step_one))
        list.step(context.getText(R.string.catalog_step_two))
        add(list)
        val done = StepList(context, colors)
        done.step(context.getText(R.string.catalog_step_one), done = true)
        done.step(context.getText(R.string.catalog_step_two))
        add(done, top = 16)
        add(Link(context, colors, R.string.catalog_link) {}, params = params(WRAP_CONTENT))
        val inline = text(context, Type.bodyMedium, colors.onSurfaceVariant)
        inline.linked(R.string.catalog_made_by, context.getString(R.string.catalog_author), colors.primary) {}
        add(inline)
    }

    private fun holdButton(onDone: (HoldButton) -> Unit = {}): HoldButton {
        lateinit var button: HoldButton
        button = HoldButton(context, colors, context.getString(R.string.catalog_hold_idle), { context.getString(R.string.catalog_hold_counting, it) }) { onDone(button) }
        return button
    }

    private fun hold() {
        section(R.string.catalog_hold)
        add(holdButton())
        add(holdButton().apply { progress = 0.5f })
        add(holdButton { it.postDelayed({ it.reset() }, 1000) })
    }

    private fun badges() {
        section(R.string.catalog_badges)
        add(
            flow(
                Badge(context, R.drawable.ic_lock, colors.primaryContainer, colors.onPrimaryContainer, glyphSize = 32).sized(72),
                Badge(context, R.drawable.ic_restaurant, colors.primaryContainer, colors.onPrimaryContainer, Cookie.Clover, 32).sized(72),
                Badge(context, R.drawable.ic_bedtime, colors.primaryContainer, colors.onPrimaryContainer, Cookie.Scallop, 32).sized(72),
                Badge(context, R.drawable.ic_work, colors.secondaryContainer, colors.onSecondaryContainer, Cookie.Six, 32).sized(72),
                gap = 12,
            ),
        )
        val icons = intArrayOf(
            R.drawable.ic_arrow_back, R.drawable.ic_battery_alert, R.drawable.ic_bedtime, R.drawable.ic_check, R.drawable.ic_chevron_right,
            R.drawable.ic_close, R.drawable.ic_error, R.drawable.ic_lock, R.drawable.ic_notifications, R.drawable.ic_open_in_new,
            R.drawable.ic_password, R.drawable.ic_pause_circle, R.drawable.ic_restaurant, R.drawable.ic_schedule,
            R.drawable.ic_screen_lock_portrait, R.drawable.ic_settings, R.drawable.ic_work,
        )
        add(flow(*icons.map { Icon(context, it, colors.onSurfaceVariant).sized(24) }.toTypedArray(), gap = 12), top = 16)
    }

    private fun <T : View> T.sized(size: Int) = apply { layoutParams = ViewGroup.LayoutParams(px(size), px(size)) }

    private fun roller() {
        section(R.string.catalog_roller)
        val roller = DurationRoller(context, colors)
        roller.setValue(95)
        add(roller, params = params(top = px(8), start = -px(16), end = -px(16)))
    }

    private fun lock() {
        section(R.string.catalog_lock)
        val dark = Colors.lock(context)
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = RoundDrawable(dark.surface, px(28).toFloat(), smooth = true)
            setPadding(px(16), px(24), px(16), px(16))
        }
        fun centred(style: TextStyle, color: Int, label: Int): TextView = text(context, style, color, label).apply {
            gravity = Gravity.CENTER
            textAlignment = TEXT_ALIGNMENT_CENTER
        }
        panel.addView(centred(Type.titleMedium, dark.onSurfaceVariant, R.string.catalog_paused), params())
        panel.addView(centred(Type.hero, dark.onSurface, R.string.catalog_hero), params(top = px(16)))
        panel.addView(centred(Type.bodyLarge, dark.onSurfaceVariant, R.string.catalog_locks_again), params(top = px(16)))
        panel.addView(ActionButton(context, dark, ActionButton.Kind.Filled, ActionButton.Size.Medium, R.string.catalog_lock_now), params(top = px(40)))
        panel.addView(ActionButton(context, dark, ActionButton.Kind.Tonal, ActionButton.Size.Medium, R.string.catalog_pause), params(top = px(8)))
        panel.addView(ActionButton(context, dark, ActionButton.Kind.Tonal, ActionButton.Size.Medium, R.string.catalog_no_pauses).apply { isEnabled = false }, params(top = px(8)))
        panel.addView(ActionButton(context, dark, ActionButton.Kind.Text, ActionButton.Size.Medium, R.string.catalog_end_early), params(top = px(8)))
        add(panel)
    }

    private fun navigation() {
        section(R.string.catalog_navigation)
        val push = button(ActionButton.Kind.Tonal, ActionButton.Size.Medium, R.string.catalog_push)
        push.setOnClickListener { activity.nav.push(CatalogRoute.Setup) }
        add(push)
        val sheet = button(ActionButton.Kind.Tonal, ActionButton.Size.Medium, R.string.catalog_sheet)
        sheet.setOnClickListener { activity.nav.push(CatalogRoute.Pause) }
        add(sheet)
        val guide = button(ActionButton.Kind.Tonal, ActionButton.Size.Medium, R.string.catalog_guide)
        guide.setOnClickListener { activity.nav.push(CatalogRoute.Guide) }
        add(guide)
        column.addView(View(context), params(height = px(24)))
    }
}

class SetupSample(private val activity: CatalogActivity) : Screen(activity, activity.colors, R.string.catalog_setup_title) {
    init {
        val colors = activity.colors
        val back = IconButton(context, colors, R.drawable.ic_arrow_back, R.string.kit_back, IconButton.Variant.Surface)
        back.setOnClickListener { activity.nav.pop() }
        val page = Scaffold(context, colors, TopBar(context, colors, navigation = back, action = TopBar.count(context, colors, context.getString(R.string.catalog_count))))
        val badge = Badge(context, R.drawable.ic_lock, colors.primaryContainer, colors.onPrimaryContainer, glyphSize = 32)
        page.column.addView(badge, params(px(72), px(72), top = px(16)))
        page.column.addView(text(context, Type.headlineLarge.emphasized(), colors.onSurface, R.string.catalog_setup_title).apply { isAccessibilityHeading = true }, params(top = px(24)))
        page.column.addView(text(context, Type.bodyLarge, colors.onSurfaceVariant, R.string.catalog_setup_body_1), params(top = px(12)))
        page.column.addView(text(context, Type.bodyLarge, colors.onSurfaceVariant).apply { text = context.getText(R.string.catalog_setup_body_2).bolded(colors.onSurface) }, params(top = px(12)))
        val allow = ActionButton(context, colors, ActionButton.Kind.Filled, ActionButton.Size.Medium, R.string.catalog_open_settings)
        allow.setOnClickListener { activity.nav.push(CatalogRoute.Settings) }
        val later = ActionButton(context, colors, ActionButton.Kind.Text, ActionButton.Size.Medium, R.string.kit_not_now)
        later.setOnClickListener { activity.nav.pop() }
        page.actions.add(allow)
        page.actions.add(later)
        addView(page, MATCH_PARENT, MATCH_PARENT)
    }
}

class SettingsSample(private val activity: CatalogActivity) : Screen(activity, activity.colors, R.string.catalog_settings) {
    init {
        val colors = activity.colors
        val back = IconButton(context, colors, R.drawable.ic_arrow_back, R.string.kit_back, IconButton.Variant.Surface)
        back.setOnClickListener { activity.nav.pop() }
        val page = Scaffold(context, colors, TopBar(context, colors, R.string.catalog_settings, back))
        val toggles = ListGroup(context, colors)
        toggles.switchRow(R.string.catalog_strict, R.string.catalog_strict_sub)
        toggles.switchRow(R.string.catalog_overlay, R.string.catalog_overlay_sub)
        page.column.addView(toggles, params(top = px(8)))
        val uninstall = ListGroup(context, colors)
        uninstall.row(context.getString(R.string.catalog_uninstall), context.getString(R.string.catalog_uninstall_sub), trailing = ListRow.Trailing.Chevron) {}
        page.column.addView(uninstall, params(top = px(16)))
        val links = ListGroup(context, colors)
        links.row(context.getString(R.string.catalog_privacy), trailing = ListRow.Trailing.External) {}
        links.row(context.getString(R.string.catalog_rate), trailing = ListRow.Trailing.External) {}
        links.row(context.getString(R.string.catalog_feedback), trailing = ListRow.Trailing.External) {}
        page.column.addView(links, params(top = px(16)))
        val made = text(context, Type.bodyMedium, colors.onSurfaceVariant).apply {
            gravity = Gravity.CENTER
            textAlignment = TEXT_ALIGNMENT_CENTER
            linked(R.string.catalog_made_by, context.getString(R.string.catalog_author), colors.primary) {}
        }
        page.column.addView(made, params(top = px(24)))
        addView(page, MATCH_PARENT, MATCH_PARENT)
    }
}

class PauseSheet(activity: CatalogActivity) : Sheet(activity, activity.colors, R.string.catalog_sheet_title) {
    init {
        header(R.string.catalog_sheet_title, R.string.catalog_sheet_body)
        val hold = HoldButton(context, colors, context.getString(R.string.catalog_hold_idle), { context.getString(R.string.catalog_hold_counting, it) }) { dismiss() }
        val keep = ActionButton(context, colors, ActionButton.Kind.Text, ActionButton.Size.Medium, R.string.catalog_keep_locked)
        keep.setOnClickListener { dismiss() }
        actions(hold, keep)
    }
}

class GuideSheet(activity: CatalogActivity) : Sheet(activity, activity.colors, R.string.catalog_guide_title) {
    init {
        header(R.string.catalog_guide_title, R.string.catalog_guide_body)
        val steps = StepList(context, colors)
        steps.step(context.getText(R.string.catalog_step_one))
        steps.step(context.getText(R.string.catalog_step_two))
        detail.addView(steps, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        detail.addView(Link(context, colors, R.string.catalog_link) {}, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
        actions(R.string.catalog_allow_background) { steps.done(0, true) }
    }
}
