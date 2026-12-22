package io.github.omerinero.aleakeys

import android.graphics.Bitmap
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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** How the keys look. */
class KeypadTest {
    @get:Rule
    val compose = createComposeRule()

    /** Parentheses and brackets are mirrored in right-to-left text, but the key writes the same. */
    @Test
    fun symbolsLookTheSameFromRightToLeft() {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                val config = AleaConfig(AleaProfile.Password, shuffle = AleaShuffle.Never, blockScreenCapture = false)
                AleaSecureKeyboard(state = rememberAleaKeyboardState(config)) { it.wipe() }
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
