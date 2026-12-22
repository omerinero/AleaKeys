package io.github.omerinero.aleakeys

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import org.junit.Assert.assertTrue
import org.junit.Test

class RightToLeftTest : KeyboardViewTest(AleaConfig(AleaProfile.Password, shuffle = AleaShuffle.Never)) {
    /** Parentheses and brackets are mirrored in right-to-left text, but the key writes the same. */
    @Test
    fun symbolsLookTheSame() {
        tap("Symbols")
        val labels = listOf("(", ")", "[", "<")
        val expected = labels.map(::draw)
        onMain { container.layoutDirection = View.LAYOUT_DIRECTION_RTL }
        labels.zip(expected).forEach { (label, image) -> assertTrue(label, image.sameAs(draw(label))) }
        assertTrue(!expected[0].sameAs(expected[1]))
    }

    private fun draw(label: String): Bitmap {
        val key = keyView(label)
        val bitmap = Bitmap.createBitmap(key.width, key.height, Bitmap.Config.ARGB_8888)
        onMain { key.draw(Canvas(bitmap)) }
        return bitmap
    }
}
