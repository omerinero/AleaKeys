package io.github.omerinero.aleakeys.internal.model

import io.github.omerinero.aleakeys.internal.InternalAleaKeysApi

/**
 * A row of keys, in display order.
 *
 * @property hasFixedKeys Rows with fixed keys fill the whole width and follow the layout direction.
 * The others are centered, have keys of the same size and always go from left to right.
 */
@InternalAleaKeysApi
public data class KeyRow(val keys: List<Key>, val hasFixedKeys: Boolean) {
    /** Relative width of a key of this row. */
    public fun width(key: Key): Int = if (hasFixedKeys) key.width else 1
}
