package io.github.omerinero.aleakeys.internal.engine

import io.github.omerinero.aleakeys.AleaActionKey
import io.github.omerinero.aleakeys.AleaConfig
import io.github.omerinero.aleakeys.AleaShuffle
import io.github.omerinero.aleakeys.internal.model.KeyRole
import io.github.omerinero.aleakeys.internal.model.KeyRow
import io.github.omerinero.aleakeys.internal.model.Layout
import io.github.omerinero.aleakeys.internal.model.PageId

/**
 * Behavior of the keyboard: every event produces a new state and the effects to run.
 *
 * It must match the other platform. `test-resources/` verifies it.
 */
internal class KeyboardStateMachine(
    private val config: AleaConfig,
    layout: Layout,
    private val shuffler: Shuffler,
) {
    private val arranger = KeyArranger(config)
    private val firstPage = layout.pages.first().id

    /** Rows of every page in their unshuffled positions. */
    private val pages: Map<PageId, List<KeyRow>> = layout.pages.associate { it.id to arranger.arrange(it) }

    var state: KeyboardState = KeyboardState(
        page = firstPage,
        shift = ShiftState.Off,
        rows = placeKeys(firstPage),
        maximumRowCount = pages.values.maxOf { it.size },
        hasTopBar = arranger.hasTopBar,
    )
        private set

    fun handle(event: KeyboardEvent): List<KeyboardEffect> {
        val effects = mutableListOf<KeyboardEffect>()
        var page = state.page
        var shift = state.shift
        var movesKeys = config.shuffle == AleaShuffle.OnEachKeystroke
        when (event) {
            KeyboardEvent.Show -> {
                page = firstPage
                shift = ShiftState.Off
                movesKeys = true
            }
            is KeyboardEvent.KeyPressed -> {
                val key = event.key
                effects += KeyboardEffect.DeliverBytes(if (shift == ShiftState.Off) key.value else key.shiftedValue)
                if (key.role == KeyRole.Character) {
                    if (shift == ShiftState.Once) shift = ShiftState.Off
                } else {
                    movesKeys = movesKeys || config.shuffle == AleaShuffle.OnEachWord
                }
            }
            // A second tap locks. It does not depend on time because the key may move in between.
            KeyboardEvent.Shift -> shift = when (shift) {
                ShiftState.Off -> ShiftState.Once
                ShiftState.Once -> ShiftState.Locked
                ShiftState.Locked -> ShiftState.Off
            }
            is KeyboardEvent.PageSwitch -> {
                page = event.page
                movesKeys = true
            }
            KeyboardEvent.Delete -> effects += KeyboardEffect.DeleteLast
            KeyboardEvent.Confirm -> effects += when (config.actionKey) {
                AleaActionKey.Confirm -> KeyboardEffect.Submit
                AleaActionKey.Send -> KeyboardEffect.Send
            }
            // With `OnEachKeystroke`, the confirm key has already moved them.
            KeyboardEvent.InputAccepted -> movesKeys = config.shuffle != AleaShuffle.OnEachKeystroke
            KeyboardEvent.ReshuffleRequested -> movesKeys = true
        }
        val rows = if (movesKeys) placeKeys(page) else state.rows
        if (movesKeys && config.shuffle != AleaShuffle.Never) effects += KeyboardEffect.Reshuffle
        state = state.copy(page = page, shift = shift, rows = rows)
        return effects
    }

    private fun placeKeys(page: PageId): List<KeyRow> {
        val rows = pages.getValue(page)
        return if (config.shuffle == AleaShuffle.Never) rows else arranger.shuffle(rows, shuffler)
    }
}
