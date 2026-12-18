package io.github.omerinero.aleakeys

import android.graphics.Typeface

/** Visual style. Sizes are in dp, except [labelSize], which is in sp. */
public data class AleaTheme(
    val lightColors: AleaColors = AleaColors.Light,
    val darkColors: AleaColors = AleaColors.Dark,
    val typeface: Typeface? = null,
    val labelSize: Float = 26f,
    val keyHeight: Float = 52f,
    val keySpacing: Float = 6f,
    val cornerRadius: Float = 8f,
)

/** Colors as ARGB integers. */
public data class AleaColors(
    val background: Int,
    val key: Int,
    val label: Int,
) {
    public companion object {
        public val Light: AleaColors = AleaColors(
            background = 0xFFD1D6DB.toInt(),
            key = 0xFFFFFFFF.toInt(),
            label = 0xFF000000.toInt(),
        )

        public val Dark: AleaColors = AleaColors(
            background = 0xFF1C1C1C.toInt(),
            key = 0xFF424242.toInt(),
            label = 0xFFFFFFFF.toInt(),
        )
    }
}
