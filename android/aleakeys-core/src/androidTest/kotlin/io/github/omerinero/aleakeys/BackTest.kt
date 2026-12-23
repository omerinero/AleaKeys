package io.github.omerinero.aleakeys

import android.app.Activity
import android.content.Intent
import android.view.KeyEvent
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Hosts a field in an app that does not use back callbacks. */
class BackKeyActivity : Activity()

/** Back and Confirm close the keyboard of a field and leave the screen open. */
class BackTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private lateinit var activity: Activity
    private lateinit var content: FrameLayout
    private lateinit var fields: List<EditText>

    @After
    fun finish() = instrumentation.runOnMainSync { activity.finish() }

    @Test
    fun backClosesTheKeyboard() = checkBack(Activity::class.java)

    @Test
    fun backClosesTheKeyboardWithoutBackCallbacks() = checkBack(BackKeyActivity::class.java)

    @Test
    fun confirmClosesTheKeyboard() = check(Activity::class.java) {
        instrumentation.runOnMainSync {
            val views = arrayListOf<View>()
            content.findViewsWithText(views, "Confirm", View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION)
            views.single().performClick()
        }
    }

    private fun checkBack(activityClass: Class<out Activity>) =
        check(activityClass) { instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK) }

    private fun check(activityClass: Class<out Activity>, close: () -> Unit) {
        open(activityClass)
        assertEquals("keyboard shown", 2, content.childCount)

        close()
        instrumentation.waitForIdleSync()

        assertEquals("keyboard hidden", 1, content.childCount)
        // Before Android 9 a cleared focus moves to the next field, which would open its keyboard.
        assertTrue("no field focused", fields.none { it.hasFocus() })
        assertFalse("screen still open", activity.isFinishing)
    }

    private fun open(activityClass: Class<out Activity>) {
        instrumentation.setInTouchMode(true)
        val intent = Intent(instrumentation.context, activityClass).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        activity = instrumentation.startActivitySync(intent)
        instrumentation.runOnMainSync {
            val column = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
            fields = List(2) { EditText(activity).also(column::addView) }
            activity.setContentView(column)
            content = activity.findViewById(android.R.id.content)
            fields.forEach { AleaKeyboard().attachTo(it) }
            fields.first().requestFocus()
        }
        instrumentation.waitForIdleSync()
    }
}
