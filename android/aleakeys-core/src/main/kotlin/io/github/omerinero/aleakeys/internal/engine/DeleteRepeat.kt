package io.github.omerinero.aleakeys.internal.engine

import io.github.omerinero.aleakeys.internal.InternalAleaKeysApi

/** When [TouchGuard.touchHeld] is called while a finger stays on a key. */
@InternalAleaKeysApi
public object DeleteRepeat {
    public const val DELAY_MILLISECONDS: Long = 500
    public const val INTERVAL_MILLISECONDS: Long = 100
}
