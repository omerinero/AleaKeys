package io.github.omerinero.aleakeys.internal.engine

/** Fisher–Yates shuffle, exactly as defined in ADR 0003. */
internal class Shuffler(private val source: RandomSource) {
    fun <T> shuffle(items: List<T>): List<T> {
        val result = items.toMutableList()
        for (index in result.lastIndex downTo 1) {
            val other = nextIndex(bound = index + 1)
            result[index] = result[other].also { result[other] = result[index] }
        }
        return result
    }

    /** An unbiased index below [bound]: the bytes that would favor the lowest indices are discarded. */
    private fun nextIndex(bound: Int): Int {
        require(bound in 1..BYTE_VALUES) { "A byte cannot choose among $bound items" }
        val limit = BYTE_VALUES - BYTE_VALUES % bound
        while (true) {
            val byte = source.nextByte()
            if (byte < limit) return byte % bound
        }
    }

    private companion object {
        const val BYTE_VALUES = 256
    }
}
