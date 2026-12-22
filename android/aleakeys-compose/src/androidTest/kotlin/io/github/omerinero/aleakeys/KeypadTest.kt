package io.github.omerinero.aleakeys

import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Holding delete, the top bar, the digits of other languages and screen readers. */
class KeypadTest {
    @get:Rule
    val compose = createComposeRule()

    private val submitted = mutableListOf<String>()
    private val events = mutableListOf<AleaEvent>()
    private val lengths get() = events.filterIsInstance<AleaEvent.InputChanged>().map { it.length }
    private var isShown by mutableStateOf(true)
    private val topBar = AleaReshuffleKeyPosition.Top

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
    fun slowPressesWorkInAScreenThatHandlesTaps() {
        var screenTaps = 0
        showWithDigits(Modifier.pointerInput(Unit) { detectTapGestures { screenTaps++ } })
        val key = centerOf("1")
        touch { down(key) }
        compose.mainClock.advanceTimeBy(700)
        touch { up() }
        assertEquals(listOf(21), lengths)
        events.clear()

        val delete = centerOf("Delete")
        touch { down(delete) }
        compose.mainClock.advanceTimeBy(850)
        touch { up() }
        assertTrue("$lengths", lengths.size in 3..5)
        assertEquals("taps on keys do not reach the screen", 0, screenTaps)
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

    @Test
    fun theTopBarHasOnlyAnIconAtTheTrailingEdge() {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                Keyboard(AleaConfig(AleaProfile.Password, reshuffleKeyPosition = topBar))
            }
        }
        for (value in LayoutDirection.entries) {
            direction = value
            compose.waitForIdle()
            val icon = compose.onNodeWithContentDescription("Shuffle keys").fetchSemanticsNode()
            with(icon.layoutInfo.density) {
                assertEquals(44.dp.toPx(), icon.size.width.toFloat(), 1f)
                assertEquals(44.dp.toPx(), icon.size.height.toFloat(), 1f)
                val width = compose.onRoot().fetchSemanticsNode().size.width
                val center = icon.boundsInRoot.center.x
                val edge = if (value == LayoutDirection.Ltr) width - center else center
                assertTrue("$edge", edge < 30.dp.toPx())
            }
            assertTrue(listOf("a", "p", "Delete", "Confirm").all { centerOf(it).y > icon.boundsInRoot.bottom })
        }
        tap("a")
        events.clear()
        tap("Shuffle keys")
        assertEquals(listOf<AleaEvent>(AleaEvent.Reshuffled), events)
        tap("Confirm")
        assertEquals(listOf("a"), submitted)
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

    @Test
    fun theKeysShowTheDigitsOfTheLanguageAndWriteAscii() {
        compose.setContent {
            val configuration = Configuration(LocalConfiguration.current)
            configuration.setLocale(Locale.forLanguageTag("ar-EG"))
            CompositionLocalProvider(LocalConfiguration provides configuration) { Keyboard(AleaConfig()) }
        }
        listOf("\u0661", "\u0662", "\u0660", "\u0669", "Confirm").forEach(::tap)
        assertEquals(listOf("1209"), submitted)
    }

    @Test
    fun screenReadersFindAndPressEveryKindOfKey() {
        compose.setContent {
            Keyboard(AleaConfig(AleaProfile.Message, reshuffleKeyPosition = topBar))
        }
        val buttons = compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .fetchSemanticsNodes()
        // 26 letters and shift, new line, two pages, reshuffle, space, delete and send.
        assertEquals(34, buttons.size)
        val labels = buttons.map { it.config.getOrNull(SemanticsProperties.ContentDescription)?.single() }
        assertTrue(labels.none { it.isNullOrBlank() })
        assertEquals(34, labels.toSet().size)
        assertTrue(buttons.all { it.config.contains(SemanticsActions.OnClick) })

        listOf(
            "Shift", "Shift on", "Caps lock on", "a", "Space", "New line", "Delete", "Digits", "1", "Symbols", "$",
            "Letters", "Shuffle keys", "Send",
        ).forEach { label ->
            compose.onNodeWithContentDescription(label).performSemanticsAction(SemanticsActions.OnClick)
            compose.waitForIdle()
        }
        assertEquals(listOf("a 1$"), submitted)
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
    private fun showWithDigits(screen: Modifier = Modifier, onEvent: (AleaEvent) -> Unit = {}) {
        compose.setContent {
            Box(screen) {
                if (isShown) Keyboard(AleaConfig(shuffle = AleaShuffle.OnEachKeystroke), onEvent)
            }
        }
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
