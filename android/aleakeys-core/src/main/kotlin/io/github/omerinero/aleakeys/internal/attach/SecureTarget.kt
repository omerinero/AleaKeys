package io.github.omerinero.aleakeys.internal.attach

import io.github.omerinero.aleakeys.AleaSecureBuffer
import io.github.omerinero.aleakeys.internal.InternalAleaKeysApi

/** Keeps the input in wipeable buffers, and wipes the ones that it submitted too. */
@InternalAleaKeysApi
public class SecureTarget(
    private val lengthRange: IntRange,
    private val onSubmit: (AleaSecureBuffer) -> Unit,
) : InputTarget {
    private var buffer: AleaSecureBuffer
    private val submitted = mutableListOf<AleaSecureBuffer>()

    init {
        require(lengthRange.first > 0 && !lengthRange.isEmpty()) { "Invalid length range" }
        buffer = AleaSecureBuffer(lengthRange.last)
    }

    // Every layout is ASCII, so a character is always one byte.
    override val length: Int get() = buffer.size

    override fun deliver(bytes: List<Byte>) {
        buffer.append(bytes)
    }

    override fun deleteLast() {
        buffer.removeLast()
    }

    override fun submit(dismiss: Boolean): Boolean {
        if (buffer.size !in lengthRange) return false
        val result = buffer
        buffer = AleaSecureBuffer(lengthRange.last)
        submitted.removeAll { it.size == 0 }
        submitted += result
        onSubmit(result)
        return true
    }

    override fun wipe() {
        buffer.wipe()
        submitted.forEach { it.wipe() }
        submitted.clear()
    }
}
