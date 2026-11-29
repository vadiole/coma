package vadiole.brick.ui.kit

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.LayerDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import vadiole.brick.R
import kotlin.math.max
import kotlin.math.sqrt

// https://m3.material.io/components/buttons/specs
class ActionButton(context: Context, private val colors: Colors, private var kind: Kind, private val size: Size, label: Int = 0) : Button(context, null, 0) {
    enum class Kind { Filled, Tonal, Outlined, Text }

    enum class Size(val height: Int, val side: Int, val pressed: Float) {
        XSmall(32, 12, 8f),
        Small(40, 16, 8f),
        Medium(56, 24, 12f),
    }

    private val shape = RoundDrawable(smooth = true)
    private val rest = dp(size.height / 2f)
    private val squeezed = dp(size.pressed)
    private val morph = Motion.effectsDefault.animator(0.5f, rest) {
        shape.radius = it
        invalidateOutline()
    }
    private var ready = false
    private var container = Color.TRANSPARENT
    private var content = Color.TRANSPARENT
    private var shownContainer = Color.TRANSPARENT
    private var shownContent = Color.TRANSPARENT
    private var change: ValueAnimator? = null

    init {
        ready = true
        style((if (size == Size.Medium) Type.titleMedium else Type.labelLarge).tabular())
        if (label != 0) setText(label)
        isAllCaps = false
        gravity = Gravity.CENTER
        textAlignment = View.TEXT_ALIGNMENT_CENTER
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        stateListAnimator = null
        minHeight = dp(max(size.height, TARGET))
        minimumHeight = minHeight
        minWidth = dp(TARGET)
        minimumWidth = minWidth
        setPadding(dp(size.side), 0, dp(size.side), 0)
        shape.radius = rest
        shape.insetY = dp((max(size.height, TARGET) - size.height) / 2)
        clipToOutline = true
        when (kind) {
            Kind.Filled -> tint(colors.primary, colors.onPrimary)
            Kind.Tonal -> tint(colors.secondaryContainer, colors.onSecondaryContainer)
            Kind.Outlined -> {
                shape.stroke = dp(1f)
                shape.strokeColor = colors.outlineVariant
                tint(Color.TRANSPARENT, colors.onSurfaceVariant)
            }
            Kind.Text -> tint(Color.TRANSPARENT, colors.primary)
        }
    }

    fun tint(container: Int, content: Int) {
        this.container = container
        this.content = content
        background = LayerDrawable(arrayOf(shape, ripple(content, null, ColorDrawable(Color.WHITE))))
        paint()
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        if (ready) paint()
    }

    private fun paint() {
        change?.cancel()
        change = null
        shownContainer = targetContainer()
        shownContent = targetContent()
        setTextColor(shownContent)
        shape.color = shownContainer
    }

    private fun targetContent(): Int = if (isEnabled) content else (colors.onSurface and 0xFFFFFF) or (0x61 shl 24)

    private fun targetContainer(): Int =
        if (isEnabled || Color.alpha(container) == 0) container else (colors.onSurface and 0xFFFFFF) or (0x1A shl 24)

    fun change(kind: Kind, label: CharSequence, enabled: Boolean = true, animate: Boolean = true) {
        val sameLabel = text.toString() == label.toString()
        if (kind == this.kind && sameLabel && enabled == isEnabled && change == null) return
        val fromContainer = shownContainer
        val fromContent = shownContent
        this.kind = kind
        container = when (kind) {
            Kind.Filled -> colors.primary
            Kind.Tonal -> colors.secondaryContainer
            Kind.Outlined, Kind.Text -> Color.TRANSPARENT
        }
        content = when (kind) {
            Kind.Filled -> colors.onPrimary
            Kind.Tonal -> colors.onSecondaryContainer
            Kind.Outlined -> colors.onSurfaceVariant
            Kind.Text -> colors.primary
        }
        shape.stroke = if (kind == Kind.Outlined) dp(1f) else 0f
        shape.strokeColor = colors.outlineVariant
        background = LayerDrawable(arrayOf(shape, ripple(content, null, ColorDrawable(Color.WHITE))))
        ready = false
        isEnabled = enabled
        ready = true
        contentDescription = null
        if (!animate || !isLaidOut || !animatorsEnabled) {
            text = label
            paint()
            return
        }
        change?.cancel()
        val toContainer = targetContainer()
        val toContent = targetContent()
        var swapped = sameLabel
        change = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = CHANGE_MS
            interpolator = null
            addUpdateListener {
                val t = it.animatedFraction
                val eased = Motion.standard.getInterpolation(t)
                shownContainer = blendColor(fromContainer, toContainer, eased)
                shape.color = shownContainer
                if (!swapped && t >= SWAP_AT) {
                    swapped = true
                    text = label
                }
                val ink = blendColor(fromContent, toContent, eased)
                shownContent = ink
                val fade = if (sameLabel) 1f else if (t < SWAP_AT) 1f - t / SWAP_AT else Motion.decelerate.getInterpolation((t - SWAP_AT) / (1f - SWAP_AT))
                setTextColor(withAlpha(ink, Color.alpha(ink) / 255f * fade))
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (change !== animation) return
                    change = null
                    if (!swapped) text = label
                    shownContainer = toContainer
                    shownContent = toContent
                    shape.color = toContainer
                    setTextColor(toContent)
                }
            })
            start()
        }
    }

    override fun drawableStateChanged() {
        super.drawableStateChanged()
        if (!ready) return
        morph.animateTo(if (isPressed) squeezed else rest)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        change?.end()
        morph.snapTo(rest)
        shape.radius = rest
        invalidateOutline()
    }

    private companion object {
        const val TARGET = 48
        const val CHANGE_MS = 240L
        const val SWAP_AT = 0.33f
    }
}

// https://m3.material.io/components/icon-buttons/specs
class IconButton(context: Context, private val colors: Colors, icon: Int, label: Int, val variant: Variant = Variant.Standard) : ImageButton(context, null, 0) {
    enum class Variant { Standard, Filled, Tonal, Outlined, Surface }

    private val shape = RoundDrawable(smooth = true)
    private val rest = dp(20f)
    private val squeezed = dp(8f)
    private val morph = Motion.effectsDefault.animator(0.5f, rest) {
        shape.radius = it
        invalidateOutline()
    }
    private var ready = false
    private var container = Color.TRANSPARENT
    private var content = Color.TRANSPARENT

    init {
        ready = true
        setImageResource(icon)
        scaleType = ScaleType.CENTER
        contentDescription = context.getString(label)
        tooltipText = contentDescription
        shape.radius = rest
        shape.insetX = dp(4)
        shape.insetY = dp(4)
        clipToOutline = true
        when (variant) {
            Variant.Standard -> tint(Color.TRANSPARENT, colors.onSurfaceVariant)
            Variant.Filled -> tint(colors.primary, colors.onPrimary)
            Variant.Tonal -> tint(colors.secondaryContainer, colors.onSecondaryContainer)
            Variant.Outlined -> {
                shape.stroke = dp(1f)
                shape.strokeColor = colors.outlineVariant
                tint(Color.TRANSPARENT, colors.onSurfaceVariant)
            }
            Variant.Surface -> tint(colors.surfaceContainerHighest, colors.onSurfaceVariant)
        }
    }

    fun tint(container: Int, content: Int) {
        this.container = container
        this.content = content
        background = LayerDrawable(arrayOf(shape, ripple(content, null, ColorDrawable(Color.WHITE))))
        paint()
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        if (ready) paint()
    }

    private fun paint() {
        val ink = colors.onSurface and 0xFFFFFF
        imageTintList = ColorStateList.valueOf(if (isEnabled) content else ink or (0x61 shl 24))
        shape.color = if (isEnabled || Color.alpha(container) == 0) container else ink or (0x1A shl 24)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(dp(48), dp(48))
    }

    override fun drawableStateChanged() {
        super.drawableStateChanged()
        if (!ready) return
        morph.animateTo(if (isPressed) squeezed else rest)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        morph.snapTo(rest)
        shape.radius = rest
        invalidateOutline()
    }
}

// https://m3.material.io/components/app-bars/specs
class TopBar(context: Context, private val colors: Colors, title: Int = 0, navigation: IconButton? = null, action: View? = null, large: Boolean = false) :
    LinearLayout(context) {
    private val fill = ColorDrawable(colors.surface)
    private var lifted = false
    private val lift = Motion.effectsDefault.animator(0.01f) { fill.color = mixColor(colors.surface, colors.surfaceContainer, it) }
    private val heading = text(context, Type.titleLarge.emphasized().tabular(), colors.onSurface, title)
    private var collapsed = !large
    private val reveal = Motion.effectsDefault.animator(0.01f) { heading.alpha = it }
    private val pill = text(context, Type.labelSmall.tabular(), colors.onPrimaryContainer).apply {
        background = RoundDrawable(colors.primaryContainer, dp(9f))
        gravity = Gravity.CENTER
        maxLines = 1
        setPadding(dp(7), 0, dp(7), 0)
        alpha = 0f
        accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    private val pillFade = Motion.effectsDefault.animator(0.01f) { pill.alpha = it.coerceIn(0f, 1f) }
    private val pillScale = Motion.spatialFast.animator(0.01f, 1f) {
        val scale = it.coerceAtLeast(0f)
        pill.scaleX = scale
        pill.scaleY = scale
    }

    private val box = object : FrameLayout(context) {
        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val free = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
            heading.measure(widthMeasureSpec, free)
            pill.measure(MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(dp(PILL_HEIGHT), MeasureSpec.EXACTLY))
            setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), heading.measuredHeight)
        }

        override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
            heading.layout(0, 0, heading.measuredWidth, heading.measuredHeight)
            val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
            val x = if (rtl) r - l - pill.measuredWidth else 0
            val y = heading.measuredHeight - dp(1)
            pill.layout(x, y, x + pill.measuredWidth, y + pill.measuredHeight)
            pill.pivotX = if (rtl) pill.measuredWidth.toFloat() else 0f
            pill.pivotY = pill.measuredHeight / 2f
        }
    }

    var title: CharSequence
        get() = heading.text
        set(value) {
            heading.text = value
        }

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        background = fill
        clipChildren = false
        if (navigation != null) addView(navigation, linear(WRAP_CONTENT, WRAP_CONTENT, start = dp(if (navigation.variant == IconButton.Variant.Standard) 4 else 12)))
        heading.apply {
            isAccessibilityHeading = true
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        box.clipChildren = false
        box.addView(heading)
        box.addView(pill)
        addView(box, linear(0, WRAP_CONTENT, weight = 1f, start = dp(if (navigation == null) 16 else if (navigation.variant == IconButton.Variant.Standard) 4 else 12), end = if (action == null) dp(16) else dp(4)))
        if (action != null) addView(action, linear(WRAP_CONTENT, WRAP_CONTENT, end = if (action is IconButton) dp(4) else dp(16)))
        onBars { bars ->
            setPadding(bars.left, bars.top, bars.right, 0)
            minimumHeight = dp(HEIGHT) + bars.top
        }
        minimumHeight = dp(HEIGHT)
        fade(false)
    }

    fun pillOverhang(): Int {
        val boxTop = paddingTop + (measuredHeight - paddingTop - box.measuredHeight) / 2
        return boxTop + heading.measuredHeight - dp(1) + dp(PILL_HEIGHT) - measuredHeight
    }

    fun collapse(value: Boolean) {
        if (collapsed == value) return
        collapsed = value
        fade(isLaidOut)
    }

    fun lift(value: Boolean) {
        if (lifted == value) return
        lifted = value
        tint(isLaidOut)
    }

    fun delta(value: CharSequence?) {
        val animate = isLaidOut && isShown
        if (value != null) {
            pill.text = value
            pill.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
            pillScale.snapTo(1f)
            pill.scaleX = 1f
            pill.scaleY = 1f
            if (animate) pillFade.animateTo(1f) else {
                pillFade.snapTo(1f)
                pill.alpha = 1f
            }
        } else {
            pill.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            if (animate) {
                pillScale.animateTo(0f)
                pillFade.animateTo(0f)
            } else {
                pillFade.snapTo(0f)
                pill.alpha = 0f
            }
        }
    }

    private fun fade(animate: Boolean) {
        heading.importantForAccessibility = if (collapsed) IMPORTANT_FOR_ACCESSIBILITY_YES else IMPORTANT_FOR_ACCESSIBILITY_NO
        val target = if (collapsed) 1f else 0f
        if (animate) reveal.animateTo(target) else {
            reveal.snapTo(target)
            heading.alpha = target
        }
    }

    private fun tint(animate: Boolean) {
        val target = if (lifted) 1f else 0f
        if (animate) lift.animateTo(target) else {
            lift.snapTo(target)
            fill.color = if (lifted) colors.surfaceContainer else colors.surface
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        tint(false)
        fade(false)
        pillScale.snapTo(1f)
        pillFade.snapTo(pill.alpha)
    }

    companion object {
        const val HEIGHT = 64
        private const val PILL_HEIGHT = 18

        fun count(context: Context, colors: Colors, value: CharSequence) = text(context, Type.labelLarge, colors.onSurfaceVariant).apply { text = value }
    }
}

class Badge(context: Context, icon: Int, container: Int, content: Int, cookie: Cookie = Cookie.Nine, private val glyphSize: Int = 24) : View(context) {
    private val shape = CookieDrawable(container, cookie)
    private val glyph: Drawable = context.getDrawable(icon)!!.mutate()

    init {
        glyph.setTint(content)
    }

    var rotate: Float
        get() = shape.rotation
        set(value) {
            shape.rotation = value
            invalidate()
        }

    fun tint(container: Int, content: Int) {
        shape.color = container
        glyph.setTint(content)
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        shape.setBounds(0, 0, w, h)
        val half = dp(glyphSize) / 2
        glyph.setBounds(w / 2 - half, h / 2 - half, w / 2 + half, h / 2 + half)
    }

    override fun onDraw(canvas: Canvas) {
        shape.draw(canvas)
        glyph.draw(canvas)
    }
}

class Icon(context: Context, icon: Int, private val tint: Int) : ImageView(context) {
    private var halo = 0
    private val slash = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }

    init {
        setImageResource(icon)
        imageTintList = ColorStateList.valueOf(tint)
    }

    fun cross(halo: Int) {
        this.halo = halo
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (halo == 0) return
        val reach = dp(SLASH) / 2f / sqrt(2f)
        val cx = width / 2f
        val cy = height / 2f
        slash.color = halo
        slash.strokeWidth = dp(SLASH_WIDTH + 2 * SLASH_HALO)
        canvas.drawLine(cx - reach, cy - reach, cx + reach, cy + reach, slash)
        slash.color = tint
        slash.strokeWidth = dp(SLASH_WIDTH)
        canvas.drawLine(cx - reach, cy - reach, cx + reach, cy + reach, slash)
    }

    private companion object {
        const val SLASH = 26f
        const val SLASH_WIDTH = 2f
        const val SLASH_HALO = 2f
    }
}

// https://m3.material.io/components/lists/specs
class ListGroup(context: Context, private val colors: Colors) : LinearLayout(context) {
    init {
        orientation = VERTICAL
    }

    fun row(
        title: CharSequence,
        sub: CharSequence? = null,
        lead: Int = 0,
        trailing: ListRow.Trailing = ListRow.Trailing.None,
        value: CharSequence? = null,
        crossed: Boolean = false,
        onClick: (() -> Unit)? = null,
    ): ListRow = add(ListRow(context, colors, title, sub, lead, trailing, value, onClick, crossed))

    fun add(row: ListRow): ListRow {
        addView(row, linear(top = if (childCount == 0) 0 else dp(2)))
        for (index in 0 until childCount) {
            val each = getChildAt(index) as? ListRow ?: continue
            each.shape(dp(if (index == 0) OUTER else INNER), dp(if (index == childCount - 1) OUTER else INNER))
        }
        return row
    }

    private companion object {
        const val OUTER = 16f
        const val INNER = 4f
    }
}

class ListRow(
    context: Context,
    colors: Colors,
    title: CharSequence,
    sub: CharSequence? = null,
    lead: Int = 0,
    trailing: Trailing = Trailing.None,
    value: CharSequence? = null,
    onClick: (() -> Unit)? = null,
    crossed: Boolean = false,
) : LinearLayout(context) {
    enum class Trailing { None, Chevron, External, Switch, Check }

    private val fill = RoundDrawable(colors.surfaceContainer)
    private val ink = colors.onSurface
    private val muted = colors.onSurfaceVariant
    private var restTop = 0f
    private var restBottom = 0f
    private val morph = Motion.effectsDefault.animator(0.01f) { paintShape(it) }
    private val tappable = onClick != null
    private val label = text(context, Type.bodyLarge, ink).apply { text = title }
    private val detail: TextView? = sub?.let { text(context, Type.bodyMedium, muted).apply { text = it } }
    private val trail: TextView? = value?.let { text(context, Type.labelSmall, muted).apply { text = it } }
    val toggle: Toggle? = if (trailing == Trailing.Switch) Toggle(context, colors) else null
    private val mark: Icon? = if (trailing == Trailing.Check) Icon(context, R.drawable.ic_check, colors.primary) else null

    var checked: Boolean
        get() = toggle?.checked ?: (mark?.visibility == VISIBLE)
        set(value) {
            toggle?.checked = value
            mark?.visibility = if (value) VISIBLE else INVISIBLE
        }

    fun title(text: CharSequence) {
        label.text = text
    }

    fun value(text: CharSequence?) {
        trail?.text = text
        trail?.visibility = if (text.isNullOrEmpty()) GONE else VISIBLE
    }

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = dp(if (sub == null) 56 else 72)
        setPaddingRelative(dp(16), dp(10), dp(16), dp(10))
        background = if (tappable) ripple(ink, fill) else fill
        if (lead != 0) addView(Icon(context, lead, muted).apply { if (crossed) cross(fill.color) }, linear(dp(20), dp(20), end = dp(12)))
        val main = LinearLayout(context).apply {
            orientation = VERTICAL
            addView(label, linear())
            if (detail != null) addView(detail, linear())
        }
        addView(main, linear(0, WRAP_CONTENT, weight = 1f))
        if (trail != null) addView(trail, linear(WRAP_CONTENT, WRAP_CONTENT, start = dp(12)))
        val icon = when (trailing) {
            Trailing.Chevron -> R.drawable.ic_chevron_right
            Trailing.External -> R.drawable.ic_open_in_new
            else -> 0
        }
        if (icon != 0) addView(Icon(context, icon, muted), linear(dp(20), dp(20), start = dp(12)))
        if (mark != null) {
            mark.visibility = INVISIBLE
            addView(mark, linear(dp(24), dp(24), start = dp(12)))
        }
        if (toggle != null) {
            toggle.isDuplicateParentStateEnabled = true
            toggle.isClickable = false
            toggle.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            addView(toggle, linear(WRAP_CONTENT, WRAP_CONTENT, start = dp(12)))
        }
        if (tappable) {
            setOnClickListener { onClick?.invoke() }
        } else {
            isClickable = false
            isFocusable = false
        }
    }

    fun valueStyle(style: TextStyle) {
        trail?.style(style)
    }

    fun shape(top: Float, bottom: Float) {
        restTop = top
        restBottom = bottom
        paintShape(morph.value)
    }

    private fun paintShape(fraction: Float) {
        val pressed = dp(PRESSED)
        val f = fraction.coerceIn(0f, 1f)
        fill.top = lerp(restTop, pressed, f)
        fill.bottom = lerp(restBottom, pressed, f)
    }

    override fun drawableStateChanged() {
        super.drawableStateChanged()
        if (!tappable) return
        morph.animateTo(if (isPressed) 1f else 0f)
    }

    override fun getAccessibilityClassName(): CharSequence = when {
        toggle != null -> android.widget.Switch::class.java.name
        mark != null -> android.widget.RadioButton::class.java.name
        tappable -> Button::class.java.name
        else -> super.getAccessibilityClassName()
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        if (toggle != null || mark != null) info.setCheckedCompat(checked)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        morph.snapTo(0f)
        paintShape(0f)
    }

    private companion object {
        const val PRESSED = 16f
    }
}
