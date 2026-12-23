package io.github.omerinero.aleakeys

import android.view.accessibility.AccessibilityNodeInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** What a screen reader finds in a keyboard with every kind of key. */
class AccessibilityTest : KeyboardViewTest(
    AleaConfig(AleaProfile.Message, showReshuffleKey = true, reshuffleKeyPosition = AleaReshuffleKeyPosition.Top),
) {
    @Test
    fun everyKeyIsAButtonWithALabel() {
        val nodes = keyNodes()
        // 26 letters and shift, new line, two pages, reshuffle, space, delete and send.
        assertEquals(34, nodes.size)
        for (node in nodes) {
            assertTrue(!node.contentDescription.isNullOrBlank())
            assertEquals("android.widget.Button", node.className)
            assertTrue(node.isClickable && node.isEnabled && node.isVisibleToUser)
        }
        assertEquals(nodes.size, nodes.map { it.contentDescription }.toSet().size)
    }

    @Test
    fun everyKindOfKeyCanBeClicked() {
        click("Shift")
        click("Shift on")
        click("Caps lock on")
        click("a")
        click("Space")
        click("New line")
        assertEquals(listOf(1, 2, 3), lengths)
        click("Delete")
        assertEquals(listOf(1, 2, 3, 2), lengths)
        click("Digits")
        click("1")
        click("Symbols")
        click("$")
        click("Letters")
        events.clear()
        click("Shuffle keys")
        assertEquals(listOf<AleaEvent>(AleaEvent.Reshuffled), events)
        click("Send")
        assertEquals(listOf("a 1$"), submitted)
    }

    private fun click(label: String) = onMain {
        assertTrue(keyView(label).performAccessibilityAction(AccessibilityNodeInfo.ACTION_CLICK, null))
    }
}
