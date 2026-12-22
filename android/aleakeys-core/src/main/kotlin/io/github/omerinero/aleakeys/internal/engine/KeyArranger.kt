package io.github.omerinero.aleakeys.internal.engine

import io.github.omerinero.aleakeys.AleaActionKey
import io.github.omerinero.aleakeys.AleaConfig
import io.github.omerinero.aleakeys.AleaReshuffleKeyPosition
import io.github.omerinero.aleakeys.AleaShuffle
import io.github.omerinero.aleakeys.internal.model.Key
import io.github.omerinero.aleakeys.internal.model.KeyRole
import io.github.omerinero.aleakeys.internal.model.KeyRow
import io.github.omerinero.aleakeys.internal.model.Page

/** Decides which keys are visible and where they can be, as defined in ADR 0003. */
internal class KeyArranger(private val config: AleaConfig) {
    private val showsReshuffleKey = config.showReshuffleKey && config.shuffle != AleaShuffle.Never

    /** Whether the first row of every page is a bar with only the reshuffle key. */
    val hasTopBar: Boolean = showsReshuffleKey && config.reshuffleKeyPosition == AleaReshuffleKeyPosition.Top

    /** The visible keys of [page] in their unshuffled positions. */
    fun arrange(page: Page): List<KeyRow> {
        val topBar = page.rows.flatten().filter(::isInTopBar)
        val visibleRows = page.rows.map { row -> row.filter { isVisible(it) && !isInTopBar(it) } }
        val floating = visibleRows.flatten().filter(::isFloating)
        val (characterRows, fixedRows) = visibleRows
            .map { row -> row.filterNot(::isFloating) }
            .filter { it.isNotEmpty() }
            .partition { row -> row.all(::isShuffled) }
        val rows = addFloatingKeys(floating, characterRows, page.columns).map { KeyRow(it, hasFixedKeys = false) } +
            fixedRows.map { KeyRow(it, hasFixedKeys = true) }
        return if (hasTopBar) listOf(KeyRow(topBar, hasFixedKeys = true)) + rows else rows
    }

    /** Moves every key that is not fixed to a random position. */
    fun shuffle(rows: List<KeyRow>, shuffler: Shuffler): List<KeyRow> {
        val shuffled = shuffler.shuffle(rows.flatMap { it.keys }.filter(::isShuffled)).iterator()
        return rows.map { row -> row.copy(keys = row.keys.map { if (isShuffled(it)) shuffled.next() else it }) }
    }

    private fun addFloatingKeys(floating: List<Key>, rows: List<List<Key>>, columns: Int): List<List<Key>> {
        if (floating.isEmpty()) return rows
        val keys = rows.flatten() + floating
        var sizes = rows.map { it.size }.toMutableList()
        if (keys.size <= sizes.size * columns) {
            // Fill the gaps, starting from the last row.
            var remaining = floating.size
            for (index in sizes.indices.reversed()) {
                val added = minOf(remaining, columns - sizes[index])
                sizes[index] += added
                remaining -= added
            }
        } else {
            val count = (keys.size + columns - 1) / columns
            sizes = MutableList(count) { keys.size / count + if (it < keys.size % count) 1 else 0 }
        }
        val next = keys.iterator()
        return sizes.map { size -> List(size) { next.next() } }
    }

    private fun isVisible(key: Key): Boolean = when (key.role) {
        KeyRole.Space -> config.showSpaceKey
        KeyRole.Newline -> config.showNewlineKey
        KeyRole.Reshuffle -> showsReshuffleKey
        KeyRole.Confirm -> config.actionKey == AleaActionKey.Confirm
        KeyRole.Send -> config.actionKey == AleaActionKey.Send
        KeyRole.Character, KeyRole.Shift, KeyRole.PageSwitch, KeyRole.Delete -> true
    }

    private fun isInTopBar(key: Key): Boolean = hasTopBar && key.role == KeyRole.Reshuffle

    /** Whether the key leaves its fixed position to be shuffled among the characters. */
    private fun isFloating(key: Key): Boolean = config.shuffle != AleaShuffle.Never && when (key.role) {
        KeyRole.Shift, KeyRole.PageSwitch -> config.shuffleModifierKeys
        KeyRole.Space -> config.shuffleSpace
        else -> false
    }

    private fun isShuffled(key: Key): Boolean = key.isShufflable || isFloating(key)
}
