package io.github.omerinero.aleakeys.internal.model

import io.github.omerinero.aleakeys.internal.InternalAleaKeysApi

@InternalAleaKeysApi
public enum class PageId { Letters, Digits, Symbols }

/** @property columns Maximum number of keys in a row of characters. */
internal data class Page(val id: PageId, val columns: Int, val rows: List<List<Key>>)
