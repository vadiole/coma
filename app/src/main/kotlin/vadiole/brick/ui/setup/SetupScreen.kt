package vadiole.brick.ui.setup

import android.content.Context
import android.view.Gravity
import android.view.animation.PathInterpolator
import vadiole.brick.R
import vadiole.brick.Tuning
import vadiole.brick.session.Requirement
import vadiole.brick.ui.common.Palette
import vadiole.brick.ui.common.PrimaryButton
import vadiole.brick.ui.common.Screen
import vadiole.brick.ui.common.Text
import vadiole.brick.ui.common.TextButton
import vadiole.brick.ui.common.animatorsEnabled
import vadiole.brick.ui.common.body
import vadiole.brick.ui.common.px
import vadiole.brick.ui.common.title

enum class SetupStep(val requirement: Requirement, val title: Int, val body: IntArray, val button: Int) {
    LockScreen(Requirement.ScreenLock, R.string.setup_lock_title, intArrayOf(R.string.setup_lock_body), R.string.setup_open_settings),
    Admin(Requirement.Admin, R.string.setup_admin_title, intArrayOf(R.string.setup_admin_body, R.string.setup_admin_next), R.string.setup_continue),
    AdminDeclined(Requirement.Admin, R.string.setup_admin_title, intArrayOf(R.string.setup_admin_declined, R.string.setup_admin_retry), R.string.setup_try_again),
    AdminOff(Requirement.Admin, R.string.setup_admin_off_title, intArrayOf(R.string.setup_admin_off_body), R.string.setup_turn_on),
    Notifications(Requirement.Notifications, R.string.setup_notifications_title, intArrayOf(if (Tuning.END_NOTICE) R.string.setup_notifications_body_notice else R.string.setup_notifications_body), R.string.setup_continue),
    NotificationsRetry(Requirement.Notifications, R.string.setup_notifications_title, intArrayOf(R.string.setup_notifications_declined), R.string.setup_continue),
    NotificationsDeclined(Requirement.Notifications, R.string.setup_notifications_title, intArrayOf(R.string.setup_notifications_declined), R.string.setup_open_settings),
    NotificationsHidden(Requirement.LockScreenNotifications, R.string.setup_notifications_title, intArrayOf(R.string.setup_notifications_hidden), R.string.setup_open_settings),
    ChannelHidden(Requirement.LockScreenNotifications, R.string.setup_notifications_title, intArrayOf(R.string.setup_notifications_channel), R.string.setup_open_settings),
    Background(Requirement.Background, R.string.setup_background_title, intArrayOf(R.string.setup_background_body), R.string.setup_open_settings),
    Overlay(Requirement.Overlay, R.string.setup_overlay_title, intArrayOf(R.string.setup_overlay_body, R.string.setup_overlay_next), R.string.setup_open_settings),
    Tile(Requirement.Tile, R.string.setup_tile_title, intArrayOf(R.string.setup_tile_body), R.string.setup_add_tile),
    TileManual(Requirement.Tile, R.string.setup_tile_title, intArrayOf(R.string.setup_tile_body, R.string.setup_tile_manual), R.string.setup_done),
    Battery(Requirement.Battery, R.string.setup_battery_title, intArrayOf(R.string.setup_battery_body, R.string.setup_battery_next), R.string.setup_continue),
    BatteryAgain(Requirement.Battery, R.string.setup_battery_title, intArrayOf(R.string.setup_battery_again, R.string.setup_battery_next), R.string.setup_continue),
    ;

    val optional: Boolean get() = !requirement.blocking
}

class SetupScreen(
    context: Context,
    palette: Palette,
    private val onAction: (SetupStep) -> Unit,
    private val onSkip: (SetupStep) -> Unit,
) : Screen(context, palette, Gravity.TOP) {
    private val name = context.getString(R.string.app_name)
    private val heading = Text(context).title(palette)
    private val paragraphs = List(3) { Text(context).body(palette) }
    private val block = listOf(heading) + paragraphs
    private val notNow = TextButton(context, palette, context.getString(R.string.setup_not_now)).apply {
        visibility = INVISIBLE
        setOnClickListener { step?.takeIf { it.optional && !switching }?.let(onSkip) }
    }
    private val button = PrimaryButton(context, palette, "", fill = palette.accent, ink = palette.lightInk).apply {
        guarded = true
        setOnClickListener { step?.takeIf { !switching }?.let(onAction) }
    }
    private var switching = false
    private var pending: Pair<SetupStep, String?>? = null

    var step: SetupStep? = null
        private set
    private var extra: String? = null

    init {
        topGap = px(40f)
        content.add(heading)
        paragraphs.forEachIndexed { i, view -> content.add(view, top = if (i == 0) 24 else 16) }
        bottom.add(notNow, top = 8, height = LayoutParams.WRAP_CONTENT)
        (notNow.layoutParams as LayoutParams).apply {
            width = LayoutParams.WRAP_CONTENT
            gravity = Gravity.CENTER_HORIZONTAL
        }
        bottom.add(button, top = 16)
    }

    override val title: CharSequence? get() = heading.text

    override val primary: PrimaryButton get() = button

    fun show(next: SetupStep, extra: String? = null) {
        if (pending?.first == next && pending?.second == extra) return
        if (pending == null && step == next && this.extra == extra) return
        if (step == null || !isLaidOut || !isShown || !animatorsEnabled) {
            block.forEach { it.animate().cancel() }
            notNow.animate().cancel()
            pending = null
            switching = false
            apply(next, extra)
            block.forEach { it.alpha = 1f }
            notNow.alpha = 1f
            return
        }
        val running = pending != null
        pending = next to extra
        if (running) return
        switching = true
        val keepTitle = heading.text == context.getString(next.title, name)
        val fading = if (keepTitle) paragraphs else block
        fading.forEach { it.animate().cancel() }
        fading.forEachIndexed { i, view ->
            view.animate().alpha(0f).setStartDelay(0L).setDuration(EXIT_MS).setInterpolator(EXIT).withEndAction(if (i > 0) null else Runnable {
                val (target, more) = pending ?: return@Runnable
                pending = null
                apply(target, more)
                fading.forEachIndexed { j, faded ->
                    faded.animate().cancel()
                    faded.alpha = 0f
                    faded.animate().alpha(1f).setStartDelay(ENTER_DELAY_MS).setDuration(ENTER_MS).setInterpolator(ENTER).withEndAction(if (j > 0) null else Runnable {
                        switching = false
                    }).start()
                }
            }).start()
        }
        if (notNow.visibility == VISIBLE && !next.optional) {
            notNow.animate().cancel()
            notNow.animate().alpha(0f).setStartDelay(0L).setDuration(EXIT_MS).setInterpolator(EXIT).start()
        }
    }

    private fun apply(next: SetupStep, more: String?) {
        step = next
        extra = more
        heading.text = context.getString(next.title, name)
        val texts = next.body.map { context.getString(it, name) } + listOfNotNull(more)
        paragraphs.forEachIndexed { i, view ->
            val text = texts.getOrNull(i)
            view.text = text.orEmpty()
            view.visibility = if (text == null) GONE else VISIBLE
        }
        button.title = context.getString(next.button)
        showNotNow(next.optional)
        accessibilityPaneTitle = heading.text
        scroll.scrollTo(0, 0)
    }

    private fun showNotNow(show: Boolean) {
        notNow.animate().cancel()
        if (!show) {
            notNow.visibility = INVISIBLE
            notNow.alpha = 1f
            return
        }
        if (notNow.visibility == VISIBLE && notNow.alpha == 1f) return
        notNow.visibility = VISIBLE
        if (!isLaidOut || !animatorsEnabled || step == null) {
            notNow.alpha = 1f
            return
        }
        notNow.alpha = 0f
        notNow.animate().alpha(1f).setStartDelay(ENTER_DELAY_MS).setDuration(ENTER_MS).setInterpolator(ENTER).start()
    }

    private companion object {
        const val EXIT_MS = 140L
        const val ENTER_MS = 260L
        const val ENTER_DELAY_MS = 40L
        val ENTER = PathInterpolator(0.32f, 0.72f, 0f, 1f)
        val EXIT = PathInterpolator(0.4f, 0f, 1f, 1f)
    }
}
