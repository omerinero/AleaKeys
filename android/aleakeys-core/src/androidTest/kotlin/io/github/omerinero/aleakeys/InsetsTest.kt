package io.github.omerinero.aleakeys

import android.app.Activity
import android.app.Dialog
import android.app.UiAutomation
import android.content.Intent
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.Window
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.EditText
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Stays open when the device turns. */
class EdgeToEdgeActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.showField(Padded.entries[intent.getIntExtra(PADDED, 0)])
    }

    companion object {
        const val PADDED = "padded"
    }
}

/** The view that the app keeps out of the bars and the cutout. */
enum class Padded { Nothing, Content, Parent }

/** Shows a focused field in a window that draws behind the system bars and the cutout. */
private fun Window.showField(padded: Padded) {
    if (Build.VERSION.SDK_INT >= 30) {
        setDecorFitsSystemWindows(false)
    } else {
        @Suppress("DEPRECATION")
        decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
    }
    if (Build.VERSION.SDK_INT >= 28) {
        attributes = attributes.apply {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }
    val field = EditText(context)
    setContentView(field)
    val content = findViewById<View>(android.R.id.content)
    val view = when (padded) {
        Padded.Nothing -> null
        Padded.Content -> content
        Padded.Parent -> content.parent as View
    }
    view?.setOnApplyWindowInsetsListener { _, insets ->
        insets.safeArea().let { view.setPadding(it.left, it.top, it.right, it.bottom) }
        insets
    }
    // Focused before the first layout, as with a field that opens its keyboard with the screen.
    AleaKeyboard(AleaConfig(AleaProfile.Password)).attachTo(field)
    field.requestFocus()
}

/** Needs a device with a navigation bar at the side or a cutout in landscape. Otherwise it is skipped. */
class InsetsTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private lateinit var activity: EdgeToEdgeActivity

    @After
    fun finish() {
        if (::activity.isInitialized) instrumentation.runOnMainSync { activity.finish() }
        instrumentation.uiAutomation.setRotation(UiAutomation.ROTATION_FREEZE_0)
        instrumentation.uiAutomation.setRotation(UiAutomation.ROTATION_UNFREEZE)
    }

    @Test
    fun keysAreNotUnderTheBarsOrTheCutout() = checkRotations(open(Padded.Nothing))

    @Test
    fun theSpaceIsNotAddedTwiceIfTheAppPadsTheContent() = checkRotations(open(Padded.Content))

    @Test
    fun theSpaceIsNotAddedTwiceIfTheAppPadsTheParent() = checkRotations(open(Padded.Parent))

    @Test
    fun aDialogThatIsShownAgainStillFollowsTheDevice() {
        open(Padded.Nothing)
        lateinit var dialog: Dialog
        instrumentation.runOnMainSync {
            dialog = Dialog(activity, android.R.style.Theme_DeviceDefault_NoActionBar)
            dialog.window!!.showField(Padded.Parent)
            dialog.window!!.setLayout(MATCH_PARENT, MATCH_PARENT)
            dialog.show()
        }
        instrumentation.waitForIdleSync()
        instrumentation.runOnMainSync {
            dialog.dismiss()
            dialog.show()
        }
        checkRotations(dialog.window!!)
        instrumentation.runOnMainSync { dialog.dismiss() }
    }

    private fun open(padded: Padded): Window {
        rotate(UiAutomation.ROTATION_FREEZE_90)
        val intent = Intent(instrumentation.context, EdgeToEdgeActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra(EdgeToEdgeActivity.PADDED, padded.ordinal)
        activity = instrumentation.startActivitySync(intent) as EdgeToEdgeActivity
        return activity.window
    }

    /** The device turns while the keyboard is open. */
    private fun checkRotations(window: Window) {
        var hasSides = false
        for (rotation in listOf(
            UiAutomation.ROTATION_FREEZE_90, UiAutomation.ROTATION_FREEZE_270,
            UiAutomation.ROTATION_FREEZE_0, UiAutomation.ROTATION_FREEZE_90,
        )) {
            rotate(rotation)
            instrumentation.runOnMainSync {
                val root = window.decorView
                val safeArea = root.rootWindowInsets.safeArea()
                hasSides = hasSides || safeArea.left + safeArea.right > 0
                val keyboard = window.findViewById<ViewGroup>(android.R.id.content).getChildAt(1) as ViewGroup
                val spacing = keyboard.paddingTop
                val where = "rotation $rotation, safe area $safeArea, window ${root.width}x${root.height}"
                // The keys use exactly the safe area.
                assertEquals("left, $where", safeArea.left + spacing, keyboard.xInWindow() + keyboard.paddingLeft)
                assertEquals(
                    "right, $where",
                    root.width - safeArea.right - spacing,
                    keyboard.xInWindow() + keyboard.width - keyboard.paddingRight,
                )
                assertEquals(
                    "bottom, $where",
                    root.height - safeArea.bottom - spacing,
                    keyboard.yInWindow() + keyboard.height - keyboard.paddingBottom,
                )
            }
        }
        assumeTrue("no bar or cutout at the sides", hasSides)
    }

    private fun rotate(rotation: Int) {
        instrumentation.uiAutomation.setRotation(rotation)
        // The rotation arrives later than the call.
        SystemClock.sleep(1_500)
        instrumentation.waitForIdleSync()
    }

    private fun View.xInWindow() = IntArray(2).also(::getLocationInWindow)[0]

    private fun View.yInWindow() = IntArray(2).also(::getLocationInWindow)[1]
}

private fun WindowInsets.safeArea(): Rect {
    if (Build.VERSION.SDK_INT >= 30) {
        val area = getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
        return Rect(area.left, area.top, area.right, area.bottom)
    }
    val cutout = if (Build.VERSION.SDK_INT >= 28) displayCutout else null
    @Suppress("DEPRECATION")
    return Rect(
        maxOf(systemWindowInsetLeft, cutout?.safeInsetLeft ?: 0),
        maxOf(systemWindowInsetTop, cutout?.safeInsetTop ?: 0),
        maxOf(systemWindowInsetRight, cutout?.safeInsetRight ?: 0),
        maxOf(systemWindowInsetBottom, cutout?.safeInsetBottom ?: 0),
    )
}
