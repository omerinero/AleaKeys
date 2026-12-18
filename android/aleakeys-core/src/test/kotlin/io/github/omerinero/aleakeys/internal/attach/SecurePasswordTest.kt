package io.github.omerinero.aleakeys.internal.attach

import io.github.omerinero.aleakeys.AleaConfig
import io.github.omerinero.aleakeys.AleaProfile
import io.github.omerinero.aleakeys.AleaSecureBuffer
import io.github.omerinero.aleakeys.internal.model.KeyRole
import io.github.omerinero.aleakeys.internal.spec.LayoutSpec
import io.github.omerinero.aleakeys.key
import io.github.omerinero.aleakeys.text
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurePasswordTest {
    private val submitted = mutableListOf<AleaSecureBuffer>()
    private val session = KeyboardSession(
        AleaConfig(AleaProfile.Password),
        SecureTarget(AleaProfile.Password.defaultLength) { submitted += it },
    )

    @Test
    fun everyCharacterIsDeliveredAsUtf8() {
        val password = ('!'..'~').joinToString("")
        submit(password)

        val expected = password.toByteArray(Charsets.UTF_8)
        assertEquals(94, expected.size)
        submitted.single().withBytes { assertArrayEquals(expected, it) }
    }

    @Test
    fun wipeZeroesThePassword() {
        submit("aB3$~")
        val buffer = submitted.single()
        assertTrue(buffer.storage.any { it != 0.toByte() })

        buffer.wipe()

        assertEquals(0, buffer.size)
        assertArrayEquals(ByteArray(buffer.storage.size), buffer.storage)
        buffer.withBytes { assertEquals(0, it.size) }
    }

    /** A string cannot be observed once created, so this verifies that no code path can hold one. */
    @Test
    fun theSecurePathHasNoStrings() {
        for (type in listOf(AleaSecureBuffer::class.java, SecureTarget::class.java)) {
            val types = type.declaredFields.map { it.type } +
                type.declaredMethods.flatMap { it.parameterTypes.toList() + it.returnType } +
                type.declaredConstructors.flatMap { it.parameterTypes.toList() }
            assertTrue("$type", types.none { CharSequence::class.java.isAssignableFrom(it) })
        }
        submit("aB3$~")
        assertFalse(submitted.single().toString().contains("aB3$~"))
    }

    /** Finds each character on the keyboard, as a user does. */
    private fun submit(password: String) {
        for (character in password.map { it.toString() }) {
            val (page, key) = LayoutSpec.layout(AleaConfig(AleaProfile.Password).layout).pages.firstNotNullOf { page ->
                page.rows.flatten()
                    .find { it.role == KeyRole.Character && character in listOf(it.value.text, it.shiftedValue.text) }
                    ?.let { page.id to it }
            }
            if (session.state.page != page) session.press(session.state.rows.key("page:${page.name.lowercase()}"))
            if (character != key.value.text) session.press(session.state.rows.key("shift"))
            session.press(key)
        }
        session.press(session.state.rows.key("confirm"))
    }
}
