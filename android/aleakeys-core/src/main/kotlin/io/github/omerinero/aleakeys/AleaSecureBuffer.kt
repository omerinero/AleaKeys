package io.github.omerinero.aleakeys

/**
 * Wipeable storage for the entered characters, as ASCII bytes.
 *
 * Memory is allocated once at full capacity, so growing never leaves copies behind.
 * It is zeroed by [wipe] and when the keyboard that created it is destroyed.
 */
public class AleaSecureBuffer internal constructor(capacity: Int) {
    /** Full backing storage. Visible to tests to verify that it was zeroed. */
    internal val storage = ByteArray(capacity)

    /** The number of characters entered. */
    public var size: Int = 0
        private set

    /** Gives [block] a temporary copy of the bytes, which is zeroed as soon as [block] returns. */
    public fun <R> withBytes(block: (ByteArray) -> R): R {
        val bytes = storage.copyOf(size)
        try {
            return block(bytes)
        } finally {
            bytes.fill(0)
        }
    }

    /** Overwrites the whole buffer with zeros. */
    public fun wipe() {
        storage.fill(0)
        size = 0
    }

    /** Returns whether [bytes] fit. If not, nothing is added. */
    internal fun append(bytes: List<Byte>): Boolean {
        if (size + bytes.size > storage.size) return false
        bytes.forEach { storage[size++] = it }
        return true
    }

    /** Returns whether there was a byte to remove. */
    internal fun removeLast(): Boolean {
        if (size == 0) return false
        storage[--size] = 0
        return true
    }
}
