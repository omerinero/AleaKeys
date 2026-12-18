package io.github.omerinero.aleakeys.internal.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ShufflerTest {
    @Test
    fun systemBytesAreUniform() {
        val source = SystemRandomSource()
        val counts = IntArray(256)
        repeat(1_000_000) { counts[source.nextByte()]++ }
        // 12% of the expected count is more than 7 standard deviations.
        val expected = 1_000_000 / 256.0
        counts.forEach { assertTrue(abs(it - expected) < expected * 0.12) }
    }

    @Test
    fun shuffleIsUniform() {
        val runs = 100_000
        val shuffler = Shuffler(SystemRandomSource())
        val counts = Array(10) { IntArray(10) }
        repeat(runs) {
            shuffler.shuffle((0..9).toList()).forEachIndexed { position, digit -> counts[digit][position]++ }
        }
        // 7% of the expected count is more than 7 standard deviations.
        val expected = runs / 10.0
        counts.forEach { row -> row.forEach { assertTrue(abs(it - expected) < expected * 0.07) } }
    }

    @Test
    fun keepsEveryItem() {
        assertEquals((0..99).toList(), Shuffler(SystemRandomSource()).shuffle((0..99).toList()).sorted())
    }
}
