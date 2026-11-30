package vadiole.coma.ui.kit

import android.content.Context
import android.graphics.Color
import android.graphics.text.LineBreaker
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import vadiole.coma.R
import kotlin.math.max

class Card(context: Context, private val colors: Colors, private val kind: Kind, title: CharSequence, body: CharSequence?) : FrameLayout(context) {
    enum class Kind { Tonal, Error }

    private val container = if (kind == Kind.Error) colors.errorContainer else colors.secondaryContainer
    private val content = if (kind == Kind.Error) colors.onErrorContainer else colors.onSecondaryContainer
    private val column = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val row = ActionRow(context)
    val heading: TextView = text(context, Type.titleMedium, content).apply {
        text = title
        isAccessibilityHeading = true
        breakStrategy = LineBreaker.BREAK_STRATEGY_BALANCED
    }
    val detail: TextView = text(context, Type.bodyMedium, content).apply {
        alpha = 0.86f
        if (body == null) visibility = GONE else text = body
    }

    init {
        background = RoundDrawable(container, dp(24f), smooth = true)
        setPadding(dp(16), dp(16), dp(16), dp(16))
        column.addView(heading, linear())
        column.addView(detail, linear(top = dp(4)))
        addView(column, LayoutParams(LayoutParams.MATCH_PARENT, WRAP_CONTENT))
    }

    fun action(kind: ActionButton.Kind, label: Int, onClick: () -> Unit): ActionButton {
        val button = ActionButton(context, colors, kind, ActionButton.Size.Small, label)
        when {
            this.kind == Kind.Error && kind == ActionButton.Kind.Filled -> button.tint(colors.error, colors.onError)
            this.kind == Kind.Error && kind == ActionButton.Kind.Text -> button.tint(Color.TRANSPARENT, colors.onErrorContainer)
            this.kind == Kind.Tonal && kind == ActionButton.Kind.Text -> button.tint(Color.TRANSPARENT, colors.onSecondaryContainer)
        }
        button.setOnClickListener { onClick() }
        val slack = dp((48 - ActionButton.Size.Small.height) / 2)
        if (row.parent == null) column.addView(row, linear(top = dp(12) - slack, bottom = -slack))
        row.addView(button, LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
        return button
    }

    private class ActionRow(context: Context) : ViewGroup(context) {
        private val gap = dp(8)

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val room = MeasureSpec.getSize(widthMeasureSpec)
            var line = 0
            var lineHeight = 0
            var height = 0
            for (i in 0 until childCount) {
                val child = getChildAt(i)
                measureChild(child, widthMeasureSpec, heightMeasureSpec)
                if (line > 0 && line + gap + child.measuredWidth > room) {
                    height += lineHeight
                    line = 0
                    lineHeight = 0
                }
                line += (if (line > 0) gap else 0) + child.measuredWidth
                lineHeight = max(lineHeight, child.measuredHeight)
            }
            setMeasuredDimension(room, height + lineHeight)
        }

        override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
            val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
            val room = r - l
            var line = 0
            var top = 0
            var lineHeight = 0
            for (i in 0 until childCount) {
                val child = getChildAt(i)
                val width = child.measuredWidth
                if (line > 0 && line + gap + width > room) {
                    top += lineHeight
                    line = 0
                    lineHeight = 0
                }
                val offset = line + (if (line > 0) gap else 0)
                val left = if (rtl) offset else room - offset - width
                child.layout(left, top, left + width, top + child.measuredHeight)
                line = offset + width
                lineHeight = max(lineHeight, child.measuredHeight)
            }
        }
    }
}

class StepList(context: Context, private val colors: Colors) : LinearLayout(context) {
    private val rows = ArrayList<Step>()

    init {
        orientation = VERTICAL
    }

    fun step(text: CharSequence, done: Boolean = false): View {
        val step = Step(rows.size + 1, text, done)
        rows.add(step)
        addView(step, linear(top = if (childCount == 0) 0 else dp(2)))
        for ((index, each) in rows.withIndex()) {
            each.fill.top = dp(if (index == 0) OUTER else INNER)
            each.fill.bottom = dp(if (index == rows.lastIndex) OUTER else INNER)
        }
        return step
    }

    fun done(index: Int, value: Boolean) {
        rows.getOrNull(index)?.done(value)
    }

    private inner class Step(number: Int, label: CharSequence, done: Boolean) : LinearLayout(context) {
        val fill = RoundDrawable(colors.surfaceContainerHigh)
        private val badge = FrameLayout(context)
        private val digit = text(context, Type.labelMedium, colors.onSecondaryContainer).apply {
            text = String.format(resources.configuration.locales[0], "%d", number)
            gravity = Gravity.CENTER
            textAlignment = TEXT_ALIGNMENT_CENTER
            letterSpacing = 0f
        }
        private val check = Icon(context, R.drawable.ic_check, colors.onPrimary)
        private val circle = RoundDrawable(colors.secondaryContainer, dp(12f))
        private val line = text(context, Type.bodyMedium, colors.onSurfaceVariant)
        private val source = label

        init {
            orientation = HORIZONTAL
            background = fill
            setPadding(dp(16), dp(12), dp(16), dp(12))
            badge.background = circle
            badge.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            badge.addView(digit, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            badge.addView(check, FrameLayout.LayoutParams(dp(16), dp(16), Gravity.CENTER))
            addView(badge, linear(dp(24), dp(24), end = dp(12)))
            addView(line, linear(0, WRAP_CONTENT, weight = 1f))
            done(done)
        }

        fun done(value: Boolean) {
            circle.color = if (value) colors.primary else colors.secondaryContainer
            digit.visibility = if (value) INVISIBLE else VISIBLE
            check.visibility = if (value) VISIBLE else GONE
            line.setTextColor(if (value) colors.onSurface else colors.onSurfaceVariant)
            line.text = source.bolded(colors.onSurface)
        }
    }

    private companion object {
        const val OUTER = 16f
        const val INNER = 4f
    }
}

class Link(context: Context, colors: Colors, label: Int, onClick: () -> Unit) : TextView(context) {
    init {
        style(Type.bodyMedium)
        setTextColor(colors.primary)
        setText(label)
        paint.isUnderlineText = true
        gravity = Gravity.CENTER_VERTICAL
        minHeight = dp(48)
        accessibilityDelegate = ClickLabel(Button::class.java.name, null)
        setOnClickListener { onClick() }
    }
}

fun TextView.linked(template: Int, label: CharSequence, color: Int, onClick: () -> Unit) = linked(context.getString(template), label, color, onClick)

fun TextView.linked(source: String, label: CharSequence, color: Int, onClick: () -> Unit) {
    val token = if ("%1\$s" in source) "%1\$s" else "%s"
    val at = source.indexOf(token)
    val result = SpannableString(source.replace(token, label.toString()))
    if (at >= 0) {
        result.setSpan(object : ClickableSpan() {
            override fun onClick(widget: View) = onClick()

            override fun updateDrawState(paint: TextPaint) {
                paint.color = color
                paint.isUnderlineText = true
            }
        }, at, at + label.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }
    text = result
    movementMethod = LinkMovementMethod.getInstance()
    highlightColor = Color.TRANSPARENT
}
