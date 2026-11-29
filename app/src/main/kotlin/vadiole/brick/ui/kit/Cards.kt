package vadiole.brick.ui.kit

import android.content.Context
import android.graphics.Color
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import vadiole.brick.R

class Card(context: Context, private val colors: Colors, private val kind: Kind, title: CharSequence, body: CharSequence?, onClose: (() -> Unit)? = null) :
    FrameLayout(context) {
    enum class Kind { Tonal, Error }

    private val container = if (kind == Kind.Error) colors.errorContainer else colors.secondaryContainer
    private val content = if (kind == Kind.Error) colors.onErrorContainer else colors.onSecondaryContainer
    private val column = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private var actions = 0
    val heading: TextView = text(context, Type.titleMedium, content).apply {
        text = title
        isAccessibilityHeading = true
    }
    val detail: TextView = text(context, Type.bodyMedium, content).apply {
        alpha = 0.86f
        if (body == null) visibility = GONE else text = body
    }

    init {
        background = RoundDrawable(container, dp(24f), smooth = true)
        setPadding(dp(16), dp(16), dp(16), dp(16))
        column.addView(heading, linear(end = if (onClose != null) dp(36) else 0))
        column.addView(detail, linear(top = dp(4)))
        addView(column, LayoutParams(LayoutParams.MATCH_PARENT, WRAP_CONTENT))
        if (onClose != null) {
            val close = IconButton(context, colors, R.drawable.ic_close, R.string.kit_dismiss)
            close.tint(Color.TRANSPARENT, content)
            close.setOnClickListener { onClose() }
            addView(close, LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.TOP or Gravity.END).apply {
                topMargin = -dp(12)
                marginEnd = -dp(12)
            })
        }
    }

    fun action(kind: ActionButton.Kind, label: Int, onClick: () -> Unit): ActionButton {
        val button = ActionButton(context, colors, kind, ActionButton.Size.Medium, label)
        when {
            this.kind == Kind.Error && kind == ActionButton.Kind.Filled -> button.tint(colors.error, colors.onError)
            this.kind == Kind.Error && kind == ActionButton.Kind.Text -> button.tint(Color.TRANSPARENT, colors.onErrorContainer)
            this.kind == Kind.Tonal && kind == ActionButton.Kind.Text -> button.tint(Color.TRANSPARENT, colors.onSecondaryContainer)
        }
        button.setOnClickListener { onClick() }
        column.addView(button, linear(top = dp(if (actions == 0) FIRST_GAP else GAP)))
        actions++
        return button
    }

    private companion object {
        const val FIRST_GAP = 16
        const val GAP = 4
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
