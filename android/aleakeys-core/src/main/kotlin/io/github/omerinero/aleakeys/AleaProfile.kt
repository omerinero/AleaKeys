package io.github.omerinero.aleakeys

/**
 * Preset for a kind of input. It only provides defaults: [AleaConfig] can override every value.
 *
 * @property defaultLength Accepted input length in secure mode when none is given.
 */
public enum class AleaProfile(public val defaultLength: IntRange) {
    /** Numeric keypad for PINs. */
    Pin(4..6),

    /**
     * Printable ASCII without space. Shift and the page keys are shuffled too, so a video does not
     * reveal when uppercase letters or symbols are used.
     */
    Password(1..128),

    /**
     * Letters, digits, punctuation, space and new line, meant for field mode. For long messages,
     * prefer [AleaShuffle.OnEachWord] over the default [AleaShuffle.OnShow].
     */
    Message(1..4096),
}
