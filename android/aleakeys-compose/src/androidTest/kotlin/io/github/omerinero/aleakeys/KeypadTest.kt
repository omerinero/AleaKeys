package io.github.omerinero.aleakeys

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Holding delete, and how the keys look. */
class KeypadTest {
    @get:Rule
    val compose = createComposeRule()

    private val submitted = mutableListOf<String>()
    private val events = mutableListOf<AleaEvent>()
    private val lengths get() = events.filterIsInstance<AleaEvent.InputChanged>().map { it.length }
    private var isShown by mutableStateOf(true)

    @Test
    fun holdingDeleteRepeatsItAndLiftingDoesNotPressItAgain() {
        showWithDigits()
        val delete = centerOf("Delete")
        touch { down(delete) }
        compose.mainClock.advanceTimeBy(400)
        assertEquals("nothing before the delay", emptyList<Int>(), lengths)
        // Small movements do not stop it.
        touch { moveBy(Offset(2f, 2f)) }
        compose.mainClock.advanceTimeBy(450)
        val before = lengths.size
        assertTrue("$before", before in 3..5)
        touch { up() }
        checkNothingElseIsDeleted(before)
    }

    @Test
    fun aShortPressDeletesOnce() {
        showWithDigits()
        tap("Delete")
        checkNothingElseIsDeleted(1)
    }

    @Test
    fun movingAwayOrCancellingStopsIt() {
        showWithDigits()
        val (delete, other) = centerOf("Delete") to centerOf("1")
        touch { down(delete) }
        compose.mainClock.advanceTimeBy(650)
        touch { moveTo(other) }
        var before = lengths.size
        assertTrue("$before", before > 0)
        compose.mainClock.advanceTimeBy(500)
        touch {
            moveTo(delete)
            up()
        }
        checkNothingElseIsDeleted(before)

        touch { down(delete) }
        compose.mainClock.advanceTimeBy(650)
        touch { cancel() }
        assertTrue(lengths.size > before)
        before = lengths.size
        checkNothingElseIsDeleted(before)
    }

    @Test
    fun otherKeysDoNotRepeat() {
        showWithDigits()
        val key = centerOf("1")
        touch { down(key) }
        compose.mainClock.advanceTimeBy(900)
        assertEquals(emptyList<Int>(), lengths)
        touch { up() }
        assertEquals(listOf(21), lengths)
    }

    @Test
    fun removingTheKeyboardWhileDeleteRepeatsStopsIt() {
        showWithDigits { if (lengths.takeLast(2) == listOf(19, 18)) isShown = false }
        val delete = centerOf("Delete")
        touch { down(delete) }
        compose.mainClock.advanceTimeBy(1500)
        compose.waitForIdle()
        assertEquals(listOf(19, 18, 0), lengths)
    }

    /** Parentheses and brackets are mirrored in right-to-left text, but the key writes the same. */
    @Test
    fun symbolsLookTheSameFromRightToLeft() {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                val config = AleaConfig(AleaProfile.Password, shuffle = AleaShuffle.Never, blockScreenCapture = false)
                Keyboard(config)
            }
        }
        tap("Symbols")
        fun image(label: String) =
            compose.onNodeWithContentDescription(label).captureToImage().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)
        val labels = listOf("(", ")", "[", "<")
        val expected = labels.map(::image)
        direction = LayoutDirection.Rtl
        compose.waitForIdle()
        labels.zip(expected).forEach { (label, image) -> assertTrue(label, image.sameAs(image(label))) }
        assertTrue(!expected[0].sameAs(expected[1]))
    }

    @Composable
    private fun Keyboard(config: AleaConfig, onEvent: (AleaEvent) -> Unit = {}) = AleaSecureKeyboard(
        state = rememberAleaKeyboardState(config),
        length = 1..40,
        onEvent = {
            events += it
            onEvent(it)
        },
        onSubmit = { buffer -> submitted += buffer.withBytes { it.decodeToString() } },
    )

    /** The keys move after every press, so that a repetition could press another key by mistake. */
    private fun showWithDigits(onEvent: (AleaEvent) -> Unit = {}) {
        compose.setContent { if (isShown) Keyboard(AleaConfig(shuffle = AleaShuffle.OnEachKeystroke), onEvent) }
        repeat(20) { tap("1") }
        events.clear()
        // The test decides how long a finger stays on a key.
        compose.mainClock.autoAdvance = false
    }

    private fun checkNothingElseIsDeleted(count: Int) {
        compose.mainClock.advanceTimeBy(900)
        assertEquals((1..count).map { 20 - it }, lengths)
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
