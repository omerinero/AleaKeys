package io.github.omerinero.aleakeys

/**
 * Keyboard configuration. The defaults come from [profile].
 *
 * The values are resolved on creation, so `copy(profile = ...)` keeps those of the original profile.
 *
 * @property shuffleModifierKeys Places shift and the page keys randomly among the characters. When
 * false, a video reveals when uppercase letters or symbols are used.
 * @property showSpaceKey Alphanumeric layout only.
 * @property shuffleSpace Makes space a normal-sized key placed randomly among the characters. When
 * false, the fixed space bar reveals the length of every word.
 * @property showNewlineKey Alphanumeric layout only. Hide it for single-line fields.
 * @property showReshuffleKey Adds a key, in a fixed position, that lets the user reshuffle manually.
 * It is never shown with [AleaShuffle.Never].
 * @property blockScreenCapture Sets `FLAG_SECURE` on the window while the keyboard is visible.
 */
public data class AleaConfig(
    val profile: AleaProfile = AleaProfile.Pin,
    val layout: AleaLayout = if (profile == AleaProfile.Pin) AleaLayout.Numeric else AleaLayout.Alphanumeric,
    val shuffle: AleaShuffle = AleaShuffle.OnShow,
    val shuffleModifierKeys: Boolean = profile == AleaProfile.Password,
    val showSpaceKey: Boolean = profile == AleaProfile.Message,
    val shuffleSpace: Boolean = false,
    val showNewlineKey: Boolean = profile == AleaProfile.Message,
    val showReshuffleKey: Boolean = profile != AleaProfile.Pin,
    val actionKey: AleaActionKey = if (profile == AleaProfile.Message) AleaActionKey.Send else AleaActionKey.Confirm,
    val haptics: AleaHaptics = AleaHaptics.None,
    val blockScreenCapture: Boolean = true,
    val theme: AleaTheme = AleaTheme(),
)

public enum class AleaLayout {
    Numeric,

    /** Latin letters, digits and symbols, in pages. */
    Alphanumeric,
}

/**
 * When the keys move to new positions.
 *
 * Except with [Never], changing pages also shuffles the new page.
 */
public enum class AleaShuffle {
    /**
     * Fixed layout. **It does not protect against video-based keystroke inference**, because finger
     * positions map directly to keys.
     */
    Never,

    /**
     * New positions every time the keyboard is shown. While it stays visible, a repeated character
     * is a repeated finger position, and later inputs use the same positions unless `reshuffle()` is
     * called. Long text can be recovered by letter frequency: use [OnEachWord] for it.
     */
    OnShow,

    /** Like [OnShow], and also after every space or new line. */
    OnEachWord,

    /** New positions when the keyboard is shown and after every key press. The most protective option. */
    OnEachKeystroke,
}

/** The key that finishes the input. It stays in a fixed position. */
public enum class AleaActionKey {
    /** Sends [AleaEvent.Confirmed]. In a View field it also hides the keyboard. */
    Confirm,

    /** Sends [AleaEvent.SendRequested] and keeps the keyboard open. */
    Send,
}

public enum class AleaHaptics {
    None,

    /** The same vibration for every key. */
    Uniform,
}
