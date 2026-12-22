package io.github.omerinero.aleakeys

import android.animation.ValueAnimator
import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PinIndicatorTest {
    @get:Rule
    val compose = createComposeRule()

    private var length by mutableIntStateOf(0)
    private var isError by mutableStateOf(false)
    private var direction by mutableStateOf(LayoutDirection.Ltr)
    private val theme = AleaTheme(
        lightColors = AleaColors.Light.copy(label = LABEL),
        darkColors = AleaColors.Dark.copy(label = LABEL),
    )

    private fun show() = compose.setContent {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            Box(Modifier.padding(40.dp)) { AleaPinIndicator(length, capacity = 4, isError = isError, theme = theme) }
        }
    }

    @Test
    fun itSaysTheLengthAndTheErrorWithoutAnnouncingThem() {
        show()
        for ((value, text) in listOf(0 to 0, 3 to 3, 9 to 4, -1 to 0)) {
            length = value
            val node = compose.onNodeWithContentDescription("$text of 4 characters entered").fetchSemanticsNode()
            assertFalse(node.config.contains(SemanticsProperties.LiveRegion))
        }
        isError = true
        compose.onNodeWithContentDescription("Incorrect. 0 of 4 characters entered").assertExists()
    }

    @Test
    fun itDrawsOneDotForEachCharacterFromTheLeadingEdge() {
        show()
        length = 1
        assertEquals(listOf(true, false, false, false), dots().map { it == LABEL })
        direction = LayoutDirection.Rtl
        assertEquals(listOf(false, false, false, true), dots().map { it == LABEL })
        length = 4
        isError = true
        val colors = dots().toSet()
        assertEquals(1, colors.size)
        assertFalse(LABEL in colors)
    }

    @Test
    fun theDotsKeepTheirSizeInTheCenterOfALargerSpace() {
        compose.setContent {
            AleaPinIndicator(length = 4, capacity = 4, modifier = Modifier.size(200.dp, 60.dp), theme = theme)
        }
        val image = compose.onNodeWithContentDescription("of 4", substring = true).captureToImage().asAndroidBitmap()
        val bitmap = image.copy(Bitmap.Config.ARGB_8888, false)
        val dp = bitmap.width / 200f
        fun isDot(x: Float, y: Float) = bitmap.getPixel((x * dp).toInt(), (y * dp).toInt()) == LABEL
        // The dots measure 14 and are 16 apart, so four of them take 104.
        for (dot in 0 until 4) {
            val center = 48f + 7 + 30 * dot
            assertTrue("dot $dot", isDot(center, 30f) && isDot(center - 5, 30f) && isDot(center, 25f))
            assertFalse("above dot $dot", isDot(center, 20f))
            assertFalse("after dot $dot", isDot(center + 15, 30f))
        }
        assertFalse(isDot(40f, 30f))
    }

    @Test
    fun theShakeEndsWhereItStarted() {
        show()
        compose.waitForIdle()
        fun left() = compose.onNodeWithContentDescription("of 4", substring = true).fetchSemanticsNode().boundsInRoot.left
        val start = left()
        compose.mainClock.autoAdvance = false
        isError = true
        val positions = List(40) {
            compose.mainClock.advanceTimeByFrame()
            left()
        }
        if (ValueAnimator.areAnimatorsEnabled()) assertTrue("$positions", positions.toSet().size > 5)
        assertEquals(start, positions.last(), 0.01f)
    }

    private fun dots(): List<Int> {
        val image = compose.onNodeWithContentDescription("of 4", substring = true).captureToImage().asAndroidBitmap()
        val bitmap = image.copy(Bitmap.Config.ARGB_8888, false)
        // The dots measure 14 and are 16 apart.
        return List(4) { bitmap.getPixel((bitmap.width * (7 + 30 * it) / 104f).toInt(), bitmap.height / 2) }
    }

    private companion object {
        const val LABEL = 0xFF123456.toInt()
    }
}
