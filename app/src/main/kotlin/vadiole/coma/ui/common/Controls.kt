package vadiole.coma.ui.common

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.TextView

internal fun AccessibilityNodeInfo.setCheckedCompat(checked: Boolean) {
    isCheckable = true
    if (Build.VERSION.SDK_INT >= 36) {
        this.checked = if (checked) AccessibilityNodeInfo.CHECKED_STATE_TRUE else AccessibilityNodeInfo.CHECKED_STATE_FALSE
    } else {
        @Suppress("DEPRECATION")
        isChecked = checked
    }
}

// https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/tokens/SwitchTokens.kt
class Toggle(context: Context, private val colors: Colors) : View(context) {
    var onChange: ((Boolean) -> Unit)? = null

    var checked = false
        set(value) {
            if (field == value) return
            field = value
            settle(isLaidOut && isShown)
        }

    private val track = Paint(Paint.ANTI_ALIAS_FLAG)
    private val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(2f)
    }
    private val thumb = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private var down = false
    private val travel = Motion.spatialFast.animator(0.002f) { invalidate() }
    private val grow = Motion.spatialFast.animator(0.1f, dp(OFF.toFloat())) { invalidate() }
    private val tint = Motion.effectsDefault.animator(0.002f) { invalidate() }
    private val press = Motion.effectsDefault.animator(0.002f) { invalidate() }

    init {
        isClickable = true
        isFocusable = true
        setOnClickListener {
            checked = !checked
            onChange?.invoke(checked)
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(dp(WIDTH), dp(HEIGHT))
    }

    private fun size() = dp((if (down) PRESSED else if (checked) ON else OFF).toFloat())

    private fun settle(animate: Boolean) {
        val on = if (checked) 1f else 0f
        if (animate) {
            travel.animateTo(on)
            tint.animateTo(on)
            grow.animateTo(size())
        } else {
            travel.snapTo(on)
            tint.snapTo(on)
            grow.snapTo(size())
            invalidate()
        }
    }

    override fun drawableStateChanged() {
        super.drawableStateChanged()
        val pressed = isPressed && isEnabled
        if (pressed == down) return
        down = pressed
        press.animateTo(if (pressed) 1f else 0f)
        grow.animateTo(size())
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val w = dp(WIDTH.toFloat())
        val h = dp(HEIGHT.toFloat())
        val left = (width - w) / 2f
        val top = (height - h) / 2f
        val on = tint.value.coerceIn(0f, 1f)
        val pushed = press.value.coerceIn(0f, 1f)
        val ink = colors.onSurface
        if (isEnabled) {
            track.color = mixColor(colors.surfaceContainerHighest, colors.primary, on)
            outline.color = mixColor(colors.outline, colors.primary, on)
            val rest = mixColor(colors.outline, colors.onPrimary, on)
            val held = mixColor(colors.onSurfaceVariant, colors.primaryContainer, on)
            thumb.color = mixColor(rest, held, pushed)
        } else {
            track.color = mixColor(withAlpha(colors.surfaceContainerHighest, 0.12f), withAlpha(ink, 0.12f), on)
            outline.color = mixColor(withAlpha(ink, 0.12f), Color.TRANSPARENT, on)
            thumb.color = mixColor(withAlpha(ink, 0.38f), colors.surface, on)
        }
        rect.set(left, top, left + w, top + h)
        canvas.drawRoundRect(rect, h / 2f, h / 2f, track)
        if (Color.alpha(outline.color) != 0) {
            val half = outline.strokeWidth / 2f
            rect.inset(half, half)
            canvas.drawRoundRect(rect, h / 2f - half, h / 2f - half, outline)
        }
        val start = left + h / 2f
        val end = left + w - h / 2f
        val fraction = travel.value
        val x = if (layoutDirection == LAYOUT_DIRECTION_RTL) lerp(end, start, fraction) else lerp(start, end, fraction)
        canvas.drawCircle(x, top + h / 2f, grow.value.coerceAtLeast(0f) / 2f, thumb)
    }

    override fun getAccessibilityClassName(): CharSequence = android.widget.Switch::class.java.name

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.setCheckedCompat(checked)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        down = false
        press.snapTo(0f)
        settle(false)
    }

    private companion object {
        const val WIDTH = 52
        const val HEIGHT = 32
        const val OFF = 16
        const val ON = 24
        const val PRESSED = 28
    }
}

// https://m3.material.io/components/button-groups/specs
class ButtonGroup(context: Context, private val colors: Colors, labels: List<CharSequence>, selected: Int, private val onChange: (Int) -> Unit) :
    LinearLayout(context) {
    private val last = labels.lastIndex
    private val items = labels.mapIndexed { index, label -> Item(index, label, index == selected) }

    var selected = selected
        private set

    init {
        orientation = HORIZONTAL
        isBaselineAligned = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        items.forEach { addView(it, linear(0, dp(TARGET), weight = 1f, start = if (it.index == 0) 0 else dp(GAP))) }
    }

    fun select(index: Int, animate: Boolean = isLaidOut && isShown) {
        if (index == selected || index !in items.indices) return
        selected = index
        items.forEach { it.select(it.index == index, animate) }
        items[index].sendAccessibilityEvent(android.view.accessibility.AccessibilityEvent.TYPE_VIEW_SELECTED)
    }

    override fun getAccessibilityClassName(): CharSequence = android.widget.RadioGroup::class.java.name

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val room = MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight - dp(GAP) * items.lastIndex
        val text = items.sumOf { it.baseText().toDouble() }.toFloat()
        val pads = items.sumOf { it.pads() }
        val scale = if (text + pads > room) ((room - pads) / text * FIT_MARGIN).coerceAtMost(1f) else 1f
        items.forEach { it.fit(scale) }
        val natural = items.map { it.natural() }
        val equal = natural.all { it <= room / items.size }
        items.forEachIndexed { index, item -> (item.layoutParams as LayoutParams).weight = if (equal) 1f else natural[index] }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    override fun onRtlPropertiesChanged(layoutDirection: Int) {
        super.onRtlPropertiesChanged(layoutDirection)
        items.forEach { it.paint() }
    }

    private inner class Item(val index: Int, label: CharSequence, var on: Boolean) : FrameLayout(context) {
        private val fill = RoundDrawable(colors.secondaryContainer, smooth = true).apply { insetY = dp((TARGET - HEIGHT) / 2) }
        private val name: TextView = text(context, Type.labelLarge, colors.onSecondaryContainer).apply {
            text = label
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.CENTER
            textAlignment = TEXT_ALIGNMENT_CENTER
            setPadding(dp(8), 0, dp(8), 0)
        }
        private val shape = Motion.effectsDefault.animator(0.002f, if (on) 1f else 0f) { paint() }
        private val tint = Motion.effectsDefault.animator(0.002f, if (on) 1f else 0f) { paint() }
        private val down = Motion.effectsDefault.animator(0.005f) { paint() }

        init {
            background = ripple(colors.onSecondaryContainer, fill)
            addView(name, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
            setOnClickListener {
                if (selected == index) return@setOnClickListener
                select(index)
                onChange(index)
            }
            paint()
        }

        private val base = Paint(name.paint)

        fun baseText(): Float = base.measureText(name.text, 0, name.text.length)

        fun fit(scale: Float) {
            val size = base.textSize * scale
            if (size != name.textSize) name.setTextSize(TypedValue.COMPLEX_UNIT_PX, size)
        }

        fun pads(): Int = name.paddingLeft + name.paddingRight

        fun natural(): Float = name.paint.measureText(name.text, 0, name.text.length) + pads()

        fun select(value: Boolean, animate: Boolean) {
            on = value
            val target = if (value) 1f else 0f
            if (animate) {
                shape.animateTo(target)
                tint.animateTo(target)
            } else {
                shape.snapTo(target)
                tint.snapTo(target)
                paint()
            }
        }

        fun paint() {
            val s = shape.value
            val pushed = down.value.coerceIn(0f, 1f)
            val inner = lerp(lerp(dp(INNER), dp(HEIGHT / 2f), s), dp(PRESSED), pushed)
            val outer = dp(HEIGHT / 2f)
            fill.sides(if (index == 0) outer else inner, if (index == last) outer else inner, layoutDirection == LAYOUT_DIRECTION_RTL)
            val mix = tint.value.coerceIn(0f, 1f)
            fill.color = mixColor(colors.secondaryContainer, colors.secondary, mix)
            name.setTextColor(mixColor(colors.onSecondaryContainer, colors.onSecondary, mix))
        }

        override fun drawableStateChanged() {
            super.drawableStateChanged()
            down.animateTo(if (isPressed) 1f else 0f)
        }

        override fun getAccessibilityClassName(): CharSequence = RadioButton::class.java.name

        override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
            super.onInitializeAccessibilityNodeInfo(info)
            info.setCheckedCompat(on)
            info.collectionItemInfo = AccessibilityNodeInfo.CollectionItemInfo(0, 1, index, 1, false, on)
        }

        override fun onDetachedFromWindow() {
            super.onDetachedFromWindow()
            down.snapTo(0f)
            select(on, false)
        }
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.collectionInfo = AccessibilityNodeInfo.CollectionInfo(1, items.size, false, AccessibilityNodeInfo.CollectionInfo.SELECTION_MODE_SINGLE)
    }

    private companion object {
        const val TARGET = 48
        const val HEIGHT = 40
        const val GAP = 2
        const val FIT_MARGIN = 0.96f
        const val INNER = 8f
        const val PRESSED = 4f
    }
}
