package io.github.omerinero.aleakeys.internal.attach

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.delete

/** Writes into the state of a Compose text field. */
internal class TextFieldStateTarget(private val state: TextFieldState) : InputTarget {
    override val length: Int get() = state.text.length

    override fun deliver(bytes: List<Byte>) = state.edit {
        replace(selection.min, selection.max, bytes.toByteArray().decodeToString())
    }

    override fun deleteLast() = state.edit {
        delete(deletionStart(asCharSequence(), selection.min, selection.max), selection.max)
    }

    /** The app decides when to hide the keyboard, so there is nothing to dismiss. */
    override fun submit(dismiss: Boolean): Boolean = true

    override fun wipe() = Unit
}
