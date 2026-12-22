package io.github.omerinero.aleakeys.internal.ui

import io.github.omerinero.aleakeys.AleaTheme
import io.github.omerinero.aleakeys.internal.InternalAleaKeysApi
import io.github.omerinero.aleakeys.internal.engine.KeyboardState
import io.github.omerinero.aleakeys.internal.model.KeyRow

/** Sizes in dp. */
@InternalAleaKeysApi
public class KeyboardMetrics(private val theme: AleaTheme) {
    /** Height of the bar above the keys, and width of its key. */
    public val topBarHeight: Float = 44f

    /**
     * Height of the keys of [row]. Every page is as tall as the tallest one, so that the fixed keys do
     * not move when the page changes.
     */
    public fun keyHeight(row: KeyRow, state: KeyboardState): Float {
        if (state.hasTopBar && row === state.rows.first()) return topBarHeight
        if (row.hasFixedKeys) return theme.keyHeight
        val fixedRows = state.rows.count { it.hasFixedKeys }
        val available = (theme.keyHeight + theme.keySpacing) * (state.maximumRowCount - fixedRows)
        return available / (state.rows.size - fixedRows) - theme.keySpacing
    }
}
