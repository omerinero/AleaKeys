package io.github.omerinero.aleakeys.internal.spec

import io.github.omerinero.aleakeys.AleaLayout
import io.github.omerinero.aleakeys.internal.model.KeyRole
import io.github.omerinero.aleakeys.text
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutSpecTest {
    @Test
    fun everyLayoutIsPackagedAndValid() {
        for (layout in AleaLayout.entries.map(LayoutSpec::layout)) {
            val keys = layout.pages.flatMap { page -> page.rows.flatten() }
            assertTrue(keys.isNotEmpty())
            for (key in keys) {
                val writes = key.role in listOf(KeyRole.Character, KeyRole.Space, KeyRole.Newline)
                // The secure buffer counts one byte for each character.
                assertEquals(if (writes) 1 else 0, key.value.size)
                assertEquals(key.value.size, key.shiftedValue.size)
                assertEquals(key.role == KeyRole.PageSwitch, key.page != null)
                assertEquals(key.role in listOf(KeyRole.Character, KeyRole.PageSwitch), key.display.isNotEmpty())
            }
        }
    }

    @Test
    fun theAlphanumericLayoutCoversPrintableAscii() {
        val characters = LayoutSpec.layout(AleaLayout.Alphanumeric).pages
            .flatMap { page -> page.rows.flatten() }
            .filter { it.role == KeyRole.Character }
            .flatMap { listOf(it.value.text, it.shiftedValue.text) }
        assertEquals(('!'..'~').map { it.toString() }.toSet(), characters.toSet())
    }
}
