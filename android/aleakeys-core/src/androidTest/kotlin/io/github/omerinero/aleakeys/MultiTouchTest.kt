package io.github.omerinero.aleakeys

import android.app.Activity
import android.content.Intent
import android.graphics.Rect
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.MotionEvent.ACTION_DOWN
import android.view.MotionEvent.ACTION_MOVE
import android.view.MotionEvent.ACTION_POINTER_DOWN
import android.view.MotionEvent.ACTION_POINTER_INDEX_SHIFT
import android.view.MotionEvent.ACTION_POINTER_UP
import android.view.MotionEvent.ACTION_UP
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.FrameLayout
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** Uses the policy that moves the keys after every press, when a second finger is most dangerous. */
class MultiTouchTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val keyboard = AleaKeyboard(AleaConfig(shuffle = AleaShuffle.OnEachKeystroke))
    private val submitted = mutableListOf<String>()
    private val lengths = mutableListOf<Int>()
    private lateinit var activity: Activity
    private lateinit var container: FrameLayout

    @Before
    fun showKeyboard() {
        val intent = Intent(instrumentation.context, Activity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        activity = instrumentation.startActivitySync(intent)
        instrumentation.runOnMainSync {
            container = FrameLayout(activity)
            activity.setContentView(container)
            keyboard.onEvent = { if (it is AleaEvent.InputChanged) lengths += it.length }
            keyboard.startSecureEntry(container, 1..6) { buffer ->
                submitted += buffer.withBytes { it.decodeToString() }
            }
        }
        instrumentation.waitForIdleSync()
    }

    @After
    fun finish() = instrumentation.runOnMainSync { activity.finish() }

    @Test
    fun aSecondFingerIsIgnoredWhenTheFirstOneIsLiftedBefore() {
        val (first, second) = centerOf("1") to centerOf("2")
        send(ACTION_DOWN, first)
        send(pointer(ACTION_POINTER_DOWN, 1), first, second)
        send(pointer(ACTION_POINTER_UP, 0), first, second)
        // The keys have moved: something else is under the second finger now.
        send(ACTION_UP, second, firstId = 1)

        assertEquals(listOf(1), lengths)
        tap("Confirm")
        assertEquals(listOf("1"), submitted)
    }

    @Test
    fun aSecondFingerIsIgnoredWhenItIsLiftedBefore() {
        val (first, second) = centerOf("1") to centerOf("2")
        send(ACTION_DOWN, first)
        send(pointer(ACTION_POINTER_DOWN, 1), first, second)
        send(pointer(ACTION_POINTER_UP, 1), first, second)
        assertEquals(emptyList<Int>(), lengths)
        send(ACTION_UP, first)

        assertEquals(listOf(1), lengths)
        tap("Confirm")
        assertEquals(listOf("1"), submitted)
    }

    @Test
    fun aNewPressWorksWhileAnIgnoredFingerIsStillDown() {
        val (first, second) = centerOf("1") to centerOf("2")
        send(ACTION_DOWN, first)
        send(pointer(ACTION_POINTER_DOWN, 1), first, second)
        send(pointer(ACTION_POINTER_UP, 0), first, second)
        val third = centerOf("3")
        send(pointer(ACTION_POINTER_DOWN, 0), third, second)
        send(pointer(ACTION_POINTER_UP, 0), third, second)
        send(ACTION_UP, second, firstId = 1)

        tap("Confirm")
        assertEquals(listOf("13"), submitted)
    }

    @Test
    fun aFingerLiftedOutsideItsKeyPressesNothing() {
        val (first, other) = centerOf("1") to centerOf("Delete")
        send(ACTION_DOWN, first)
        send(ACTION_MOVE, other)
        send(ACTION_MOVE, first)
        send(ACTION_UP, first)
        assertEquals(emptyList<Int>(), lengths)

        tap("1")
        assertEquals(listOf(1), lengths)
    }

    @Test
    fun screenReadersPressKeysWithoutTouchingThem() {
        instrumentation.runOnMainSync {
            keyView("1").performAccessibilityAction(AccessibilityNodeInfo.ACTION_CLICK, null)
        }
        assertEquals(listOf(1), lengths)
    }

    private fun tap(label: String) {
        val center = centerOf(label)
        send(ACTION_DOWN, center)
        send(ACTION_UP, center)
    }

    private fun pointer(action: Int, index: Int) = action or (index shl ACTION_POINTER_INDEX_SHIFT)

    private fun send(action: Int, vararg points: Pair<Float, Float>, firstId: Int = 0) {
        val now = SystemClock.uptimeMillis()
        val properties = Array(points.size) { index ->
            MotionEvent.PointerProperties().apply {
                id = firstId + index
                toolType = MotionEvent.TOOL_TYPE_FINGER
            }
        }
        val coordinates = Array(points.size) { index ->
            MotionEvent.PointerCoords().apply {
                x = points[index].first
                y = points[index].second
                pressure = 1f
                size = 1f
            }
        }
        val event = MotionEvent.obtain(
            now, now, action, points.size, properties, coordinates, 0, 0, 1f, 1f, 0, 0,
            InputDevice.SOURCE_TOUCHSCREEN, 0,
        )
        // Not sent through the window, which drops the touches that arrive right after it opens.
        instrumentation.runOnMainSync { container.dispatchTouchEvent(event) }
        instrumentation.waitForIdleSync()
    }

    private fun centerOf(label: String): Pair<Float, Float> {
        val key = keyView(label)
        val bounds = Rect(0, 0, key.width, key.height)
        container.offsetDescendantRectToMyCoords(key, bounds)
        return bounds.exactCenterX() to bounds.exactCenterY()
    }

    private fun keyView(label: String) = container.descendants().single { it.contentDescription == label }

    private fun View.descendants(): List<View> =
        listOf(this) + ((this as? ViewGroup)?.let { group ->
            (0 until group.childCount).flatMap { group.getChildAt(it).descendants() }
        } ?: emptyList())
}
