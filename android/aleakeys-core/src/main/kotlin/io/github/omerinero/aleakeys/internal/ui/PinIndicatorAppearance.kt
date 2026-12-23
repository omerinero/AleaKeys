package io.github.omerinero.aleakeys.internal.ui

import android.content.res.Resources
import io.github.omerinero.aleakeys.AleaTheme
import io.github.omerinero.aleakeys.R
import io.github.omerinero.aleakeys.internal.InternalAleaKeysApi

/** What the length indicators of Views and Compose have in common. Sizes are in dp, times in milliseconds. */
@InternalAleaKeysApi
public object PinIndicatorAppearance {
    public const val DOT_SIZE: Float = 14f
    public const val DOT_GAP: Float = 16f
    public const val OUTLINE_WIDTH: Float = 1.5f
    public const val SHAKE_DURATION: Int = 400

    /** Positions of the shake, at equal intervals. */
    public val shakeOffsets: List<Float> = listOf(0f, -8f, 8f, -6f, 6f, -3f, 3f, 0f)

    public fun dotColor(theme: AleaTheme, isError: Boolean, isNight: Boolean): Int = when {
        isError -> if (isNight) 0xFFFF6961.toInt() else 0xFFD70015.toInt()
        else -> (if (isNight) theme.darkColors else theme.lightColors).label
    }

    /** Width of the indicator. */
    public fun width(capacity: Int): Float = capacity * DOT_SIZE + (capacity - 1) * DOT_GAP

    /** Text for screen readers. It says the length of the input, never its characters. */
    public fun accessibilityLabel(resources: Resources, length: Int, capacity: Int, isError: Boolean): String {
        val label = resources.getString(R.string.aleakeys_pin_length, length, capacity)
        return if (isError) resources.getString(R.string.aleakeys_pin_incorrect, label) else label
    }
}
