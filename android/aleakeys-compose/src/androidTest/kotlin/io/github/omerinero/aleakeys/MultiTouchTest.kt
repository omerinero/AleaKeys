package io.github.omerinero.aleakeys

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Uses the policy that moves the keys after every press, when a second finger is most dangerous. */
class MultiTouchTest {
    @get:Rule
    val compose = createComposeRule()

    private val submitted = mutableListOf<String>()
    private val lengths = mutableListOf<Int>()

    @Before
    fun showKeyboard() = compose.setContent {
        AleaSecureKeyboard(
            state = rememberAleaKeyboardState(AleaConfig(shuffle = AleaShuffle.OnEachKeystroke)),
            length = 1..6,
            onEvent = { if (it is AleaEvent.InputChanged) lengths += it.length },
            onSubmit = { buffer -> submitted += buffer.withBytes { it.decodeToString() } },
        )
    }

    @Test
    fun aSecondFingerIsIgnoredWhenTheFirstOneIsLiftedBefore() {
        val (first, second) = centerOf("1") to centerOf("2")
        touch {
            down(0, first)
            down(1, second)
            up(0)
        }
        // The keys have moved: something else is under the second finger now.
        touch { up(1) }

        assertEquals(listOf(1), lengths)
        tap("Confirm")
        assertEquals(listOf("1"), submitted)
    }

    @Test
    fun aSecondFingerIsIgnoredWhenItIsLiftedBefore() {
        val (first, second) = centerOf("1") to centerOf("2")
        touch {
            down(0, first)
            down(1, second)
            up(1)
        }
        assertEquals(emptyList<Int>(), lengths)
        touch { up(0) }

        assertEquals(listOf(1), lengths)
        tap("Confirm")
        assertEquals(listOf("1"), submitted)
    }

    @Test
    fun aNewPressWorksWhileAnIgnoredFingerIsStillDown() {
        val (first, second) = centerOf("1") to centerOf("2")
        touch {
            down(0, first)
            down(1, second)
            up(0)
        }
        // A key that is now under the ignored finger does not react until that finger is lifted.
        val label = listOf("3", "4").first { centerOf(it) != second }
        val third = centerOf(label)
        touch {
            down(0, third)
            up(0)
        }
        touch { up(1) }

        tap("Confirm")
        assertEquals(listOf("1$label"), submitted)
    }

    @Test
    fun aFingerLiftedOutsideItsKeyPressesNothing() {
        val (first, other) = centerOf("1") to centerOf("Delete")
        touch {
            down(first)
            moveTo(other)
            moveTo(first)
            up()
        }
        assertEquals(emptyList<Int>(), lengths)

        tap("1")
        assertEquals(listOf(1), lengths)
    }

    @Test
    fun screenReadersPressKeysWithoutTouchingThem() {
        compose.onNodeWithContentDescription("1").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals(listOf(1), lengths)
    }

    private fun tap(label: String) {
        val center = centerOf(label)
        touch {
            down(center)
            up()
        }
    }

    private fun touch(block: TouchInjectionScope.() -> Unit) {
        compose.onRoot().performTouchInput(block)
        compose.waitForIdle()
    }

    private fun centerOf(label: String): Offset =
        compose.onNodeWithContentDescription(label).fetchSemanticsNode().boundsInRoot.center
}
