package io.github.omerinero.aleakeys

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.MotionEvent.ACTION_DOWN
import android.view.MotionEvent.ACTION_POINTER_INDEX_SHIFT
import android.view.MotionEvent.ACTION_UP
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.FrameLayout
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Before

/** Shows a keyboard in secure mode and touches it. */
abstract class KeyboardViewTest(config: AleaConfig, private val length: IntRange = 1..6) {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    protected val keyboard = AleaKeyboard(config)
    protected val submitted = mutableListOf<String>()
    protected val events = mutableListOf<AleaEvent>()
    protected val lengths: List<Int> get() = events.filterIsInstance<AleaEvent.InputChanged>().map { it.length }
    protected lateinit var activity: Activity
    protected lateinit var container: FrameLayout

    /** The context of the views, which decides their language. */
    protected open fun viewContext(activity: Activity): Context = activity

    @Before
    fun showKeyboard() {
        val intent = Intent(instrumentation.context, Activity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        activity = instrumentation.startActivitySync(intent)
        onMain {
            container = FrameLayout(viewContext(activity))
            activity.setContentView(container)
            keyboard.onEvent = { events += it }
            keyboard.startSecureEntry(container, length) { buffer ->
                submitted += buffer.withBytes { it.decodeToString() }
            }
        }
    }

    @After
    fun finish() = instrumentation.runOnMainSync { activity.finish() }

    protected fun onMain(block: () -> Unit) {
        instrumentation.runOnMainSync(block)
        instrumentation.waitForIdleSync()
    }

    protected fun tap(label: String) {
        val center = centerOf(label)
        send(ACTION_DOWN, center)
        send(ACTION_UP, center)
    }

    protected fun pointer(action: Int, index: Int) = action or (index shl ACTION_POINTER_INDEX_SHIFT)

    protected fun send(action: Int, vararg points: Pair<Float, Float>, firstId: Int = 0, beforeDispatch: () -> Unit = {}) {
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
        onMain {
            beforeDispatch()
            // Not sent through the window, which drops the touches that arrive right after it opens.
            container.dispatchTouchEvent(event)
        }
    }

    protected fun centerOf(label: String): Pair<Float, Float> {
        val key = keyView(label)
        val bounds = Rect(0, 0, key.width, key.height)
        container.offsetDescendantRectToMyCoords(key, bounds)
        return bounds.exactCenterX() to bounds.exactCenterY()
    }

    protected fun keyView(label: String): View = container.descendants().single { it.contentDescription == label }

    protected fun keyNodes(): List<AccessibilityNodeInfo> {
        val nodes = mutableListOf<AccessibilityNodeInfo>()
        onMain { container.descendants().filter { it.isClickable }.mapTo(nodes) { it.createAccessibilityNodeInfo() } }
        return nodes
    }

    private fun View.descendants(): List<View> =
        listOf(this) + ((this as? ViewGroup)?.let { group ->
            (0 until group.childCount).flatMap { group.getChildAt(it).descendants() }
        } ?: emptyList())
}
