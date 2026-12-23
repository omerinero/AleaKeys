package io.github.omerinero.aleakeys

import android.os.SystemClock
import android.view.MotionEvent.ACTION_CANCEL
import android.view.MotionEvent.ACTION_DOWN
import android.view.MotionEvent.ACTION_MOVE
import android.view.MotionEvent.ACTION_UP
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** The keys move after every press, so that a repetition could press another key by mistake. */
class HoldDeleteTest : KeyboardViewTest(AleaConfig(shuffle = AleaShuffle.OnEachKeystroke), length = 1..40) {
    @Before
    fun enterDigits() {
        repeat(20) { tap("1") }
        events.clear()
    }

    @Test
    fun holdingDeleteRepeatsItAndLiftingDoesNotPressItAgain() {
        val delete = centerOf("Delete")
        send(ACTION_DOWN, delete)
        assertEquals("nothing before the delay", emptyList<Int>(), lengths)
        SystemClock.sleep(1000)
        var before = 0
        send(ACTION_UP, delete) { before = lengths.size }

        // 500 ms for the first one, and 100 ms for each of the others. Slow emulators may do fewer.
        assertTrue("$before", before in 2..12)
        checkNothingElseIsDeleted(before)
    }

    @Test
    fun aShortPressDeletesOnce() {
        tap("Delete")
        checkNothingElseIsDeleted(1)
    }

    @Test
    fun movingAwayStopsIt() {
        val delete = centerOf("Delete")
        send(ACTION_DOWN, delete)
        SystemClock.sleep(700)
        var before = 0
        send(ACTION_MOVE, centerOf("1")) { before = lengths.size }
        assertTrue("$before", before > 0)
        SystemClock.sleep(300)
        send(ACTION_MOVE, delete)
        send(ACTION_UP, delete)
        checkNothingElseIsDeleted(before)
    }

    @Test
    fun cancellingStopsIt() {
        send(ACTION_DOWN, centerOf("Delete"))
        SystemClock.sleep(700)
        var before = 0
        send(ACTION_CANCEL, centerOf("Delete")) { before = lengths.size }
        assertTrue("$before", before > 0)
        checkNothingElseIsDeleted(before)
    }

    @Test
    fun otherKeysDoNotRepeat() {
        val key = centerOf("1")
        send(ACTION_DOWN, key)
        SystemClock.sleep(900)
        assertEquals(emptyList<Int>(), lengths)
        send(ACTION_UP, key)
        assertEquals(listOf(21), lengths)
    }

    @Test
    fun removingTheKeyboardWhileDeleteRepeatsStopsIt() {
        keyboard.onEvent = {
            events += it
            if (it is AleaEvent.InputChanged && it.length == 18) keyboard.detach()
        }
        send(ACTION_DOWN, centerOf("Delete"))
        SystemClock.sleep(1200)
        assertEquals(listOf(19, 18, 0), lengths)
        assertEquals(0, container.childCount)
    }

    private fun checkNothingElseIsDeleted(count: Int) {
        SystemClock.sleep(700)
        assertEquals((1..count).map { 20 - it }, lengths)
    }
}
