package io.github.omerinero.aleakeys.internal.ui

import android.annotation.SuppressLint
import android.content.Context
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.TextView
import io.github.omerinero.aleakeys.AleaTheme
import io.github.omerinero.aleakeys.internal.engine.Numerals
import io.github.omerinero.aleakeys.internal.engine.ShiftState
import io.github.omerinero.aleakeys.internal.model.Key

/**
 * A single key. [KeyboardView] handles its touches, so it never looks pressed. It only receives the
 * clicks of screen readers and physical keyboards.
 */
@SuppressLint("ViewConstructor")
internal class KeyView(
    context: Context,
    private val theme: AleaTheme,
    key: Key,
    onClick: (Key) -> Unit,
) : TextView(context) {
    var key: Key = key
        private set

    init {
        gravity = Gravity.CENTER
        // In a right-to-left text, a parenthesis would look like the opposite one.
        textDirection = TEXT_DIRECTION_LTR
        maxLines = 1
        typeface = theme.typeface
        isSoundEffectsEnabled = false
        accessibilityDelegate = ButtonRole
        setOnClickListener { onClick(this.key) }
    }

    fun show(key: Key, shift: ShiftState, numerals: Numerals) {
        this.key = key
        text = key.label(shift, numerals)
        contentDescription = key.accessibilityLabel(resources, shift, numerals)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, theme.labelSize * key.labelScale)
    }

    private object ButtonRole : View.AccessibilityDelegate() {
        override fun onInitializeAccessibilityNodeInfo(
            host: View,
            info: AccessibilityNodeInfo,
        ) {
            super.onInitializeAccessibilityNodeInfo(host, info)
            info.className = Button::class.java.name
        }
    }
}
