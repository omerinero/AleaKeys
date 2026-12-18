package io.github.omerinero.aleakeys.internal.engine

/** What has to be done after an event, in order. */
internal sealed interface KeyboardEffect {
    /** Write these bytes. They are constants of the layout, not a copy of the input. */
    data class DeliverBytes(val bytes: List<Byte>) : KeyboardEffect
    data object DeleteLast : KeyboardEffect

    /** Report that the keys moved. The new positions are already in the state. */
    data object Reshuffle : KeyboardEffect

    /** Finish the input. */
    data object Submit : KeyboardEffect

    /** Send the input and wait for another one. */
    data object Send : KeyboardEffect
}
