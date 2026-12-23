package io.github.omerinero.aleakeys

import android.view.View
import android.view.View.LAYOUT_DIRECTION_LTR
import android.view.View.LAYOUT_DIRECTION_RTL
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

class TopBarTest : KeyboardViewTest(
    AleaConfig(AleaProfile.Password, reshuffleKeyPosition = AleaReshuffleKeyPosition.Top),
) {
    @Test
    fun theIconMovesTheKeysAndKeepsTheInput() {
        tap("a")
        events.clear()
        tap("Shuffle keys")
        assertEquals(listOf<AleaEvent>(AleaEvent.Reshuffled), events)
        tap("b")
        tap("Confirm")
        assertEquals(listOf("ab"), submitted)
    }

    @Test
    fun theIconIsAtTheTrailingEdgeAboveTheKeys() {
        val density = activity.resources.displayMetrics.density
        for (direction in listOf(LAYOUT_DIRECTION_LTR, LAYOUT_DIRECTION_RTL)) {
            onMain { container.layoutDirection = direction }
            val icon = keyView("Shuffle keys")
            assertEquals((44 * density).roundToInt(), icon.width)
            assertEquals((44 * density).roundToInt(), icon.height)
            assertNull(icon.background)
            val (x, y) = centerOf("Shuffle keys")
            val edge = if (direction == LAYOUT_DIRECTION_LTR) container.width - x else x
            assertTrue("$edge", edge < 30 * density)
            assertTrue(listOf("a", "p", "Delete", "Confirm").all { centerOf(it).second > y + 44 * density / 2 })
        }
    }

    @Test
    fun everyPageHasTheSameHeight() {
        fun height() = (keyView("Delete").parent.parent as View).height
        val expected = height()
        for (page in listOf("Digits", "Symbols", "Letters")) {
            tap(page)
            // Rounding each row to pixels may add up to one for each.
            assertEquals(expected.toFloat(), height().toFloat(), 6f)
        }
    }
}
