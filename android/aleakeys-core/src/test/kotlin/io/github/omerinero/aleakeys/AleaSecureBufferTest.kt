package io.github.omerinero.aleakeys

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class AleaSecureBufferTest {
    @Test
    fun wipeZeroesTheBuffer() {
        val buffer = AleaSecureBuffer(capacity = 4)
        "1234".forEach { buffer.append(listOf(it.code.toByte())) }
        buffer.withBytes { assertArrayEquals("1234".toByteArray(), it) }

        buffer.wipe()

        assertEquals(0, buffer.size)
        assertArrayEquals(ByteArray(4), buffer.storage)
    }

    @Test
    fun removingAByteZeroesIt() {
        val buffer = AleaSecureBuffer(capacity = 2)
        buffer.append(listOf(49))
        buffer.removeLast()
        buffer.removeLast()
        assertEquals(0, buffer.size)
        assertArrayEquals(ByteArray(2), buffer.storage)
    }

    @Test
    fun withBytesZeroesTheTemporaryCopy() {
        val buffer = AleaSecureBuffer(capacity = 2)
        buffer.append(listOf(49))
        val leaked = buffer.withBytes { it }
        assertArrayEquals(ByteArray(1), leaked)
    }
}
