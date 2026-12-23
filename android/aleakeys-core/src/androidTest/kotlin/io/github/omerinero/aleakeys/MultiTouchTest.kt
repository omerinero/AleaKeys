package io.github.omerinero.aleakeys

import android.view.MotionEvent.ACTION_DOWN
import android.view.MotionEvent.ACTION_MOVE
import android.view.MotionEvent.ACTION_POINTER_DOWN
import android.view.MotionEvent.ACTION_POINTER_UP
import android.view.MotionEvent.ACTION_UP
import android.view.accessibility.AccessibilityNodeInfo
import org.junit.Assert.assertEquals
import org.junit.Test

/** Uses the policy that moves the keys after every press, when a second finger is most dangerous. */
class MultiTouchTest : KeyboardViewTest(AleaConfig(shuffle = AleaShuffle.OnEachKeystroke)) {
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
        onMain {
            keyView("1").performAccessibilityAction(AccessibilityNodeInfo.ACTION_CLICK, null)
        }
        assertEquals(listOf(1), lengths)
    }
}
