package io.github.omerinero.aleakeys.internal.engine

import io.github.omerinero.aleakeys.internal.InternalAleaKeysApi
import io.github.omerinero.aleakeys.internal.model.Key
import io.github.omerinero.aleakeys.internal.model.KeyRole

/**
 * Decides which touches press a key. While a finger is on a key, the others are ignored, and a touch
 * presses nothing if its key moved. Otherwise a reshuffle could make a finger press a different key
 * than the one it was placed on.
 */
@InternalAleaKeysApi
public class TouchGuard {
    private var active: Pair<Int, Key>? = null
    private var hasRepeated = false

    /** A finger was placed on [key]. Returns whether it is followed. If not, it must be ignored. */
    public fun touchDown(pointer: Int, key: Key): Boolean {
        if (active != null) return false
        active = pointer to key
        hasRepeated = false
        return true
    }

    /**
     * A finger is still down after the time in [DeleteRepeat]. [key] is the one that is now where it was
     * placed, or `null` if it moved away. Returns whether the key is pressed now. Only delete repeats.
     */
    public fun touchHeld(pointer: Int, key: Key?): Boolean {
        if (key?.role != KeyRole.Delete || active != pointer to key) return false
        hasRepeated = true
        return true
    }

    /**
     * A finger was lifted from [key], the one that is now where it was placed, or `null` if it was
     * lifted somewhere else. Returns whether the key is pressed. A key that repeated is not.
     */
    public fun touchUp(pointer: Int, key: Key?): Boolean {
        val (activePointer, activeKey) = active ?: return false
        if (pointer != activePointer) return false
        active = null
        return key == activeKey && !hasRepeated
    }

    public fun touchCancelled(pointer: Int) {
        if (active?.first == pointer) active = null
    }
}
