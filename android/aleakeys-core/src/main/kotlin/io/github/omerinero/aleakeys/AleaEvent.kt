package io.github.omerinero.aleakeys

/** Keyboard events. They never reveal which key was pressed. */
public sealed interface AleaEvent {
    /** The input now contains [length] characters. It is 0 after the input is submitted or wiped. */
    public data class InputChanged(val length: Int) : AleaEvent

    /** The keys moved to new positions. */
    public data object Reshuffled : AleaEvent

    /** The confirm key was pressed and the input was accepted. */
    public data object Confirmed : AleaEvent

    /** The send key was pressed and the input was accepted. */
    public data object SendRequested : AleaEvent
}
