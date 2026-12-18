package io.github.omerinero.aleakeys.internal.attach

import io.github.omerinero.aleakeys.internal.InternalAleaKeysApi

/** Destination of the input. */
@InternalAleaKeysApi
public interface InputTarget {
    public val length: Int
    public fun deliver(bytes: List<Byte>)
    public fun deleteLast()

    /** Returns whether the input was accepted. With [dismiss], the input also ends. */
    public fun submit(dismiss: Boolean): Boolean

    /** Erases what this target holds. */
    public fun wipe()
}
