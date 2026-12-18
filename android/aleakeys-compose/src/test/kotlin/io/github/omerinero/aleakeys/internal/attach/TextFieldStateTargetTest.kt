package io.github.omerinero.aleakeys.internal.attach

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.text.TextRange
import org.junit.Assert.assertEquals
import org.junit.Test

class TextFieldStateTargetTest {
    @Test
    fun insertsAtTheCursorAndReplacesTheSelection() {
        val state = TextFieldState("129", TextRange(2))
        val target = TextFieldStateTarget(state)

        target.deliver(listOf(51))
        assertEquals("1239", state.text.toString())
        assertEquals(TextRange(3), state.selection)

        state.edit { selection = TextRange(3, 1) }
        target.deliver(listOf(48))
        assertEquals("109", state.text.toString())
    }

    @Test
    fun deletesWholeCharactersAndSelections() {
        val state = TextFieldState("12\uD83D\uDC4D\uD83C\uDFFD")
        val target = TextFieldStateTarget(state)

        target.deleteLast()
        assertEquals("12", state.text.toString())

        state.edit { selection = TextRange(0, 2) }
        target.deleteLast()
        target.deleteLast()
        assertEquals("", state.text.toString())
        assertEquals(0, target.length)
    }
}
