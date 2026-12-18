package io.github.omerinero.aleakeys.internal.model

import io.github.omerinero.aleakeys.internal.InternalAleaKeysApi

/**
 * A key as declared in `layouts/`.
 *
 * @property value UTF-8 bytes that the key writes. Empty if it writes nothing.
 * @property shiftedValue Bytes written while shift is on.
 * @property display Text drawn on the key. Empty if the platform draws an icon.
 * @property page Page opened by a page key.
 * @property width Relative width in a row with fixed keys.
 * @property isShufflable Whether every configuration shuffles the key.
 */
@InternalAleaKeysApi
public data class Key(
    val role: KeyRole,
    val value: List<Byte>,
    val shiftedValue: List<Byte>,
    val display: String,
    val shiftedDisplay: String,
    val page: PageId?,
    val width: Int,
    val isShufflable: Boolean,
)
