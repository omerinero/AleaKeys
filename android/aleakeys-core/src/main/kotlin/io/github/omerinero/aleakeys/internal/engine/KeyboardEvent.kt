package io.github.omerinero.aleakeys.internal.engine

import io.github.omerinero.aleakeys.internal.model.Key
import io.github.omerinero.aleakeys.internal.model.KeyRole
import io.github.omerinero.aleakeys.internal.model.PageId

/** What can happen to the keyboard. */
internal sealed interface KeyboardEvent {
    data object Show : KeyboardEvent

    /** A key that writes something was pressed. */
    data class KeyPressed(val key: Key) : KeyboardEvent
    data object Shift : KeyboardEvent
    data class PageSwitch(val page: PageId) : KeyboardEvent
    data object Delete : KeyboardEvent

    /** The key that finishes the input was pressed, whichever it is. */
    data object Confirm : KeyboardEvent

    /** The input was accepted after [Confirm]. */
    data object InputAccepted : KeyboardEvent
    data object ReshuffleRequested : KeyboardEvent

    companion object {
        /** The event of pressing [key]. */
        fun press(key: Key): KeyboardEvent = when (key.role) {
            KeyRole.Character, KeyRole.Space, KeyRole.Newline -> KeyPressed(key)
            KeyRole.Shift -> Shift
            KeyRole.PageSwitch -> PageSwitch(checkNotNull(key.page))
            KeyRole.Delete -> Delete
            KeyRole.Confirm, KeyRole.Send -> Confirm
            KeyRole.Reshuffle -> ReshuffleRequested
        }
    }
}
