package io.github.omerinero.aleakeys.flutter.example

import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Rect
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.WindowInsets
import android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
import android.view.WindowManager.LayoutParams.FLAG_SECURE
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.roundToInt

/**
 * Presses the native keys, which Dart tests cannot see. The keys are found by their description because
 * their positions are random.
 */
@RunWith(AndroidJUnit4::class)
class KeyboardTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private lateinit var activity: MainActivity

    @Before
    fun launch() {
        val intent = Intent(instrumentation.targetContext, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        activity = instrumentation.startActivitySync(intent) as MainActivity
    }

    @After
    fun finish() = instrumentation.runOnMainSync { activity.finish() }

    @Test
    fun pinArrivesAsBytes() {
        open("PIN")
        type("4321")
        tap("Confirm")
        find("Wrong PIN")
        find("Incorrect. 0 of 4 characters entered")
        find("Events: length 4, reshuffled, confirmed, length 0")

        type("19")
        find("2 of 4 characters entered")
        tap("Delete")
        type("234")
        tap("Confirm")
        find("Correct PIN")
        find("0 of 4 characters entered")
    }

    @Test
    fun shortPinIsNotAccepted() {
        open("PIN")
        type("123")
        tap("Confirm")
        find("3 of 4 characters entered")
        find("Enter 1234")
    }

    @Test
    fun reshuffle() {
        open("PIN")
        val first = digitPositions()
        tap("Reshuffle")
        find("Events: reshuffled, reshuffled")
        val second = digitPositions()
        assertNotEquals(first, second)
        tap("Shuffle keys")
        find("Events: reshuffled, reshuffled, reshuffled")
        assertNotEquals(second, digitPositions())
    }

    @Test
    fun heightAndRotation() {
        open("PIN")
        type("12")
        checkKeyboardIsAtTheBottom()
        rotate(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE)
        checkKeyboardIsAtTheBottom()
        type("34")
        // The indicator may not fit on the screen in landscape.
        rotate(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT)
        checkKeyboardIsAtTheBottom()
        find("4 of 4 characters entered")
        tap("Confirm")
        find("Correct PIN")
    }

    /** Needs the navigation bar with three buttons, or a display cutout, which are at a side in landscape. */
    @Test
    fun keysAreNotUnderTheBarsAtTheSides() {
        if (Build.VERSION.SDK_INT >= 28) {
            instrumentation.runOnMainSync {
                activity.window.attributes = activity.window.attributes.apply {
                    layoutInDisplayCutoutMode = LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
        }
        open("Password")
        rotate(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE)
        checkKeyboardIsAtTheBottom()
        val area = safeArea()
        assumeTrue(area.left > 0 || area.right > 0)
        val width = activity.window.decorView.width
        val keys = ('a'..'z').map { find("$it").visibleBounds } + find("Delete").visibleBounds
        // The margin of the keys is 3, twice.
        val margin = (6 * activity.resources.displayMetrics.density).roundToInt()
        assertEquals(area.left + margin, keys.minOf { it.left }, 2)
        assertEquals(width - area.right - margin, keys.maxOf { it.right }, 2)
        type("az")
        tap("Confirm")
        find("Received 2 bytes")
    }

    /** The screens slide in sideways, and the keys must have their final place from the start. */
    @Test
    fun keysDoNotChangeWhileTheScreenSlides() {
        rotate(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE)
        val places = mutableSetOf<Pair<Int, Int>>()
        val root = activity.window.decorView as ViewGroup
        val listener = ViewTreeObserver.OnPreDrawListener {
            root.keyboard()?.takeIf { it.width > 0 }?.let { places += it.left to it.width }
            true
        }
        instrumentation.runOnMainSync { root.viewTreeObserver.addOnPreDrawListener(listener) }
        open("Password")
        device.pressBack()
        assertTrue(device.wait(Until.gone(By.desc("Delete")), TIMEOUT))
        instrumentation.runOnMainSync { root.viewTreeObserver.removeOnPreDrawListener(listener) }
        // The transition of older Android versions scales the screen a little. The insets are much wider.
        assertEquals("$places", 1, places.map { it.first }.toSet().size)
        assertTrue("$places", places.maxOf { it.second } - places.minOf { it.second } <= root.width * 0.02f)
    }

    /** The view with the keys, inside the one of the plugin. */
    private fun ViewGroup.keyboard(): View? {
        if (javaClass.simpleName == "KeyboardHostView") return getChildAt(0)
        return (0 until childCount).firstNotNullOfOrNull { (getChildAt(it) as? ViewGroup)?.keyboard() }
    }

    @Test
    fun leavingWhileTypingWipesTheInput() {
        repeat(3) {
            open("PIN")
            find("0 of 4 characters entered")
            type("12")
            device.pressBack()
        }
        find("PIN")
    }

    @Test
    fun passwordAndMessage() {
        open("Password")
        type("ab")
        tap("Confirm")
        find("Received 2 bytes")
        device.pressBack()

        open("Message")
        type("a")
        tap("Space")
        type("b")
        tap("Send")
        find("Received 3 bytes")
        find("Events: length 3, reshuffled, send requested, length 0")
    }

    @Test
    fun screenCaptureIsBlockedOnlyWhileTheKeyboardIsVisible() {
        find("PIN")
        assertFalse(isWindowSecure())
        open("PIN")
        assertTrue(isWindowSecure())
        device.pressBack()
        assertTrue(device.wait(Until.gone(By.desc("Delete")), TIMEOUT))
        assertTrue(waitUntil { !isWindowSecure() })

        tap("Block screen capture")
        open("PIN")
        assertFalse(isWindowSecure())
    }

    private fun open(screen: String) {
        tap(screen)
        find("Delete")
        // The screen slides in: the keys are pressed when they no longer move.
        device.waitForIdle()
        Thread.sleep(500)
    }

    private fun find(description: String): UiObject2 {
        val element = device.wait(Until.findObject(By.desc(description)), TIMEOUT)
        assertTrue("Not found: $description", element != null)
        return element
    }

    private fun tap(description: String) {
        val center = find(description).visibleCenter
        device.click(center.x, center.y)
    }

    private fun type(text: String) = text.forEach { tap(it.toString()) }

    private fun digitPositions(): List<Rect> = (0..9).map { find("$it").visibleBounds }

    private fun rotate(orientation: Int) {
        instrumentation.runOnMainSync { activity.requestedOrientation = orientation }
        val isLandscape = orientation == ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        assertTrue(waitUntil { (device.displayWidth > device.displayHeight) == isLandscape })
        device.waitForIdle()
        Thread.sleep(1000)
    }

    /** The keys end above the navigation bar, and the color of the keyboard continues below them. */
    private fun checkKeyboardIsAtTheBottom() {
        val density = activity.resources.displayMetrics.density
        val root = activity.window.decorView
        // The margin of the keys is 3, twice.
        val margin = 6 * density
        val expected = (root.height - safeArea().bottom - margin).roundToInt()
        assertTrue(waitUntil { find("Confirm").visibleBounds.bottom in expected - 2..expected + 2 })
        assertEquals(52 * density, find("Delete").visibleBounds.height().toFloat(), 2f)
    }

    @Suppress("DEPRECATION")
    private fun safeArea(): Rect {
        val insets = activity.window.decorView.rootWindowInsets
        if (Build.VERSION.SDK_INT >= 30) {
            val area = insets.getInsets(WindowInsets.Type.navigationBars() or WindowInsets.Type.displayCutout())
            return Rect(area.left, area.top, area.right, area.bottom)
        }
        val cutout = if (Build.VERSION.SDK_INT >= 28) insets.displayCutout else null
        return Rect(
            maxOf(insets.stableInsetLeft, cutout?.safeInsetLeft ?: 0),
            0,
            maxOf(insets.stableInsetRight, cutout?.safeInsetRight ?: 0),
            maxOf(insets.stableInsetBottom, cutout?.safeInsetBottom ?: 0),
        )
    }

    private fun assertEquals(expected: Int, actual: Int, tolerance: Int) =
        assertEquals(expected.toFloat(), actual.toFloat(), tolerance.toFloat())

    private fun isWindowSecure() = activity.window.attributes.flags and FLAG_SECURE != 0

    private fun waitUntil(condition: () -> Boolean): Boolean {
        repeat(50) {
            if (condition()) return true
            Thread.sleep(100)
        }
        return false
    }

    private companion object {
        const val TIMEOUT = 10_000L
    }
}
