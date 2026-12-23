package io.github.omerinero.aleakeys.internal.engine

import io.github.omerinero.aleakeys.internal.InternalAleaKeysApi
import io.github.omerinero.aleakeys.internal.model.KeyRow
import io.github.omerinero.aleakeys.internal.model.PageId

/**
 * Everything that the UI needs to draw the keyboard.
 *
 * @property rows Rows of the visible page.
 * @property maximumRowCount Number of rows of the tallest page.
 * @property hasTopBar Whether the first row is the bar above the keys.
 */
@InternalAleaKeysApi
public data class KeyboardState(
    val page: PageId,
    val shift: ShiftState,
    val rows: List<KeyRow>,
    val maximumRowCount: Int,
    val hasTopBar: Boolean,
) {
    /** Number of keys in the longest row of characters. */
    public val columns: Int get() = rows.filterNot { it.hasFixedKeys }.maxOfOrNull { it.keys.size } ?: 1
}

@InternalAleaKeysApi
public enum class ShiftState {
    Off,

    /** Applies to the next character only. */
    Once,
    Locked,
}
