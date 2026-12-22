package io.github.omerinero.aleakeys

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup.LayoutParams
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

class PinIndicatorTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val density = context.resources.displayMetrics.density
    private val theme = AleaTheme(
        lightColors = AleaColors.Light.copy(label = LABEL),
        darkColors = AleaColors.Dark.copy(label = LABEL),
    )

    @Test
    fun itSaysTheLengthAndTheError() {
        val indicator = AleaPinIndicatorView(context, 6)
        assertEquals("0 of 6 characters entered", indicator.contentDescription)
        indicator.length = 3
        assertEquals("3 of 6 characters entered", indicator.contentDescription)
        indicator.isError = true
        assertEquals("Incorrect. 3 of 6 characters entered", indicator.contentDescription)
        indicator.isError = false
        assertEquals("3 of 6 characters entered", indicator.contentDescription)
        assertEquals(View.ACCESSIBILITY_LIVE_REGION_NONE, indicator.accessibilityLiveRegion)
    }

    @Test
    fun theLengthIsClampedAndTheCapacityMustBePositive() {
        val indicator = AleaPinIndicatorView(context, 4)
        indicator.length = 9
        assertEquals(4, indicator.length)
        indicator.length = -1
        assertEquals(0, indicator.length)
        assertThrows(IllegalArgumentException::class.java) { AleaPinIndicatorView(context, 0) }
    }

    @Test
    fun itDrawsOneDotForEachCharacter() {
        val indicator = AleaPinIndicatorView(context, 4, theme)
        indicator.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
        assertEquals(((4 * 14 + 3 * 16) * density).roundToInt(), indicator.measuredWidth)
        assertEquals((14 * density).roundToInt(), indicator.measuredHeight)
        indicator.layout(0, 0, indicator.measuredWidth, indicator.measuredHeight)

        indicator.length = 2
        assertEquals(listOf(LABEL, LABEL, 0, 0), indicator.dotCenters())
        indicator.isError = true
        val (first, second, third) = indicator.dotCenters()
        assertTrue(first == second && first != LABEL && first != 0)
        assertEquals(0, third)
    }

    @Test
    fun theShakeEndsWhereItStarted() {
        val intent = Intent(instrumentation.context, Activity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val activity = instrumentation.startActivitySync(intent)
        val indicator = AleaPinIndicatorView(activity, 4)
        val positions = mutableSetOf<Float>()
        instrumentation.runOnMainSync {
            activity.setContentView(indicator, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
            indicator.translationX = 20f
        }
        instrumentation.waitForIdleSync()
        instrumentation.runOnMainSync {
            indicator.viewTreeObserver.addOnPreDrawListener { positions.add(indicator.translationX) }
            indicator.isError = true
        }
        SystemClock.sleep(1000)
        instrumentation.runOnMainSync {
            assertEquals(20f, indicator.translationX, 0.01f)
            val node = indicator.createAccessibilityNodeInfo()
            assertEquals("Incorrect. 0 of 4 characters entered", node.contentDescription)
            assertTrue(node.isVisibleToUser && !node.isClickable)
            if (ValueAnimator.areAnimatorsEnabled()) assertTrue("$positions", positions.size > 2)
            activity.finish()
        }
    }

    private fun View.dotCenters(): List<Int> {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        draw(Canvas(bitmap))
        return List(4) { bitmap.getPixel(((7 + 30 * it) * density).toInt(), height / 2) }
    }

    private companion object {
        const val LABEL = 0xFF123456.toInt()
    }
}
