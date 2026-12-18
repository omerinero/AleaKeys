package io.github.omerinero.aleakeys.internal.attach

import io.github.omerinero.aleakeys.AleaConfig
import io.github.omerinero.aleakeys.AleaEvent
import io.github.omerinero.aleakeys.AleaProfile
import io.github.omerinero.aleakeys.AleaSecureBuffer
import io.github.omerinero.aleakeys.AleaShuffle
import io.github.omerinero.aleakeys.internal.model.PageId
import io.github.omerinero.aleakeys.internal.ui.KeyboardMetrics
import io.github.omerinero.aleakeys.key
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** Behavior with the random source of the system. `ConformanceTest` covers the exact results. */
class KeyboardSessionTest {
    private val events = mutableListOf<AleaEvent>()

    private fun makeSession(config: AleaConfig, onSubmit: (AleaSecureBuffer) -> Unit = {}) =
        KeyboardSession(config, SecureTarget(4..6, onSubmit)).apply { onEvent = { events += it } }

    private fun KeyboardSession.press(vararg keys: String) = keys.forEach { press(state.rows.key(it)) }

    @Test
    fun onEachKeystrokeProducesANewLayoutAfterEveryKeyPress() {
        val session = makeSession(AleaConfig(shuffle = AleaShuffle.OnEachKeystroke))
        listOf("1", "2", "delete", "3", "confirm").forEach { key ->
            val previous = session.state
            session.press(key)
            // Two consecutive shuffles are equal by chance once in 10! (3.6 million) times.
            assertNotEquals(previous, session.state)
        }
    }

    @Test
    fun theDefaultPolicyKeepsTheLayoutUntilReshuffled() {
        assertEquals(AleaShuffle.OnShow, AleaConfig().shuffle)
        val session = makeSession(AleaConfig())
        val initial = session.state
        session.press("1", "delete")
        assertEquals(initial, session.state)
        session.reshuffle()
        assertNotEquals(initial, session.state)
    }

    @Test
    fun theNewStateIsAlreadyVisibleWhenTheAppIsNotified() {
        val session = makeSession(AleaConfig())
        var drawn = session.state
        session.onStateChanged = { drawn = session.state }
        session.onEvent = { assertEquals(session.state, drawn) }
        session.show()
        session.reshuffle()
        assertEquals(session.state, drawn)
    }

    @Test
    fun wipingErasesSubmittedBuffersAndReportsAPartialInputOnce() {
        lateinit var buffer: AleaSecureBuffer
        val session = makeSession(AleaConfig()) { buffer = it }
        session.press("1", "2", "3", "4", "confirm", "5")
        assertEquals("1234", buffer.withBytes { it.decodeToString() })
        events.clear()

        session.wipe()
        session.wipe()

        assertEquals(0, buffer.storage.count { it != 0.toByte() })
        assertEquals(listOf<AleaEvent>(AleaEvent.InputChanged(0)), events)
    }

    @Test
    fun everyPageHasTheSameHeight() {
        for (profile in AleaProfile.entries) {
            val config = AleaConfig(profile, shuffleModifierKeys = false)
            val metrics = KeyboardMetrics(config.theme)
            val session = makeSession(config)
            fun height() = session.state.rows.map { metrics.keyHeight(it, session.state) + config.theme.keySpacing }.sum()
            val expected = height()
            if (profile == AleaProfile.Pin) continue
            for (page in listOf(PageId.Digits, PageId.Symbols, PageId.Letters)) {
                session.press("page:${page.name.lowercase()}")
                assertEquals(expected, height(), 0.01f)
            }
        }
    }
}
