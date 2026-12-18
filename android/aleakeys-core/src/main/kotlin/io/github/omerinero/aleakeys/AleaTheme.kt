package io.github.omerinero.aleakeys

import android.graphics.Typeface

/**
 * Visual style. Sizes are in dp, except [labelSize], which is in sp.
 *
 * @property lightColors Colors in light mode.
 * @property darkColors Colors in dark mode.
 * @property typeface Typeface of the key labels. `null` uses the system default.
 * @property labelSize Size of the key labels.
 * @property keyHeight Height of each key.
 * @property keySpacing Space between keys.
 * @property cornerRadius Corner radius of the keys.
 */
public data class AleaTheme(
    val lightColors: AleaColors = AleaColors.Light,
    val darkColors: AleaColors = AleaColors.Dark,
    val typeface: Typeface? = null,
    val labelSize: Float = 26f,
    val keyHeight: Float = 52f,
    val keySpacing: Float = 6f,
    val cornerRadius: Float = 8f,
)

/**
 * Colors of the keyboard, as ARGB integers.
 *
 * @property background Behind the keys.
 * @property key The keys.
 * @property label The key labels and icons.
 */
public data class AleaColors(
    val background: Int,
    val key: Int,
    val label: Int,
) {
    /** The default color sets. */
    public companion object {
        /** The default colors in light mode. */
        public val Light: AleaColors = AleaColors(
            background = 0xFFD1D6DB.toInt(),
            key = 0xFFFFFFFF.toInt(),
            label = 0xFF000000.toInt(),
        )

        /** The default colors in dark mode. */
        public val Dark: AleaColors = AleaColors(
            background = 0xFF1C1C1C.toInt(),
            key = 0xFF424242.toInt(),
            label = 0xFFFFFFFF.toInt(),
        )
    }
}
