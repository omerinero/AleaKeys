package io.github.omerinero.aleakeys.internal.engine

import io.github.omerinero.aleakeys.internal.InternalAleaKeysApi
import java.security.SecureRandom

/** Where the shuffle takes its random bytes from. Only the tests use one that is not the system's. */
@InternalAleaKeysApi
public fun interface RandomSource {
    /** The next byte, from 0 to 255. */
    public fun nextByte(): Int
}

/** The CSPRNG of the system. */
internal class SystemRandomSource : RandomSource {
    private val random = SecureRandom()
    private val byte = ByteArray(1)

    override fun nextByte(): Int {
        random.nextBytes(byte)
        return byte[0].toInt() and 0xFF
    }
}
