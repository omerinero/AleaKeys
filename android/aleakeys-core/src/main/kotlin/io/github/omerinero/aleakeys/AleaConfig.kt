package io.github.omerinero.aleakeys

/**
 * Keyboard configuration. The defaults come from [profile].
 *
 * The values are resolved on creation, so `copy(profile = ...)` keeps those of the original profile.
 *
 * @property profile The kind of input. It sets the defaults of the other properties.
 * @property layout The keys shown. Default: [AleaLayout.Numeric] for [AleaProfile.Pin], [AleaLayout.Alphanumeric]
 * otherwise.
 * @property shuffle When the keys move to new positions. Default: [AleaShuffle.OnShow].
 * @property shuffleModifierKeys Places shift and the page keys randomly among the characters. When
 * false, a video reveals when uppercase letters or symbols are used.
 * @property showSpaceKey Alphanumeric layout only.
 * @property shuffleSpace Makes space a normal-sized key placed randomly among the characters. When
 * false, the fixed space bar reveals the length of every word.
 * @property showNewlineKey Alphanumeric layout only. Hide it for single-line fields.
 * @property showReshuffleKey Adds a key, in a fixed position, that lets the user reshuffle manually.
 * It is never shown with [AleaShuffle.Never].
 * @property actionKey The key that finishes the input. Default: [AleaActionKey.Send] for [AleaProfile.Message],
 * [AleaActionKey.Confirm] otherwise.
 * @property haptics Vibration on key presses. Default: [AleaHaptics.None].
 * @property blockScreenCapture Sets `FLAG_SECURE` on the window while the keyboard is visible.
 * @property theme Colors, typeface, and sizes.
 * @property reshuffleKeyPosition Where the reshuffle key is. [showReshuffleKey] decides whether there is one.
 * @property numerals The digits drawn on the keys. The input always contains 0 to 9.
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
    val reshuffleKeyPosition: AleaReshuffleKeyPosition = AleaReshuffleKeyPosition.Inline,
    val numerals: AleaNumerals = AleaNumerals.Automatic,
) {
    @Deprecated("Only for code compiled with version 1.0.0", level = DeprecationLevel.HIDDEN)
    public constructor(
        profile: AleaProfile = AleaProfile.Pin,
        layout: AleaLayout = if (profile == AleaProfile.Pin) AleaLayout.Numeric else AleaLayout.Alphanumeric,
        shuffle: AleaShuffle = AleaShuffle.OnShow,
        shuffleModifierKeys: Boolean = profile == AleaProfile.Password,
        showSpaceKey: Boolean = profile == AleaProfile.Message,
        shuffleSpace: Boolean = false,
        showNewlineKey: Boolean = profile == AleaProfile.Message,
        showReshuffleKey: Boolean = profile != AleaProfile.Pin,
        actionKey: AleaActionKey = if (profile == AleaProfile.Message) AleaActionKey.Send else AleaActionKey.Confirm,
        haptics: AleaHaptics = AleaHaptics.None,
        blockScreenCapture: Boolean = true,
        theme: AleaTheme = AleaTheme(),
    ) : this(
        profile, layout, shuffle, shuffleModifierKeys, showSpaceKey, shuffleSpace, showNewlineKey, showReshuffleKey,
        actionKey, haptics, blockScreenCapture, theme, AleaReshuffleKeyPosition.Inline, AleaNumerals.Automatic,
    )

    @Deprecated("Only for code compiled with version 1.0.0", level = DeprecationLevel.HIDDEN)
    public fun copy(
        profile: AleaProfile = this.profile,
        layout: AleaLayout = this.layout,
        shuffle: AleaShuffle = this.shuffle,
        shuffleModifierKeys: Boolean = this.shuffleModifierKeys,
        showSpaceKey: Boolean = this.showSpaceKey,
        shuffleSpace: Boolean = this.shuffleSpace,
        showNewlineKey: Boolean = this.showNewlineKey,
        showReshuffleKey: Boolean = this.showReshuffleKey,
        actionKey: AleaActionKey = this.actionKey,
        haptics: AleaHaptics = this.haptics,
        blockScreenCapture: Boolean = this.blockScreenCapture,
        theme: AleaTheme = this.theme,
    ): AleaConfig = AleaConfig(
        profile, layout, shuffle, shuffleModifierKeys, showSpaceKey, shuffleSpace, showNewlineKey, showReshuffleKey,
        actionKey, haptics, blockScreenCapture, theme, reshuffleKeyPosition, numerals,
    )
}

/** The set of keys. */
public enum class AleaLayout {
    /** Digits 0 to 9. */
    Numeric,

    /** Latin letters, digits and symbols, in pages. */
    Alphanumeric,
}

/**
 * When the keys move to new positions.
 *
 * Except with [Never], the keys also move when a page is opened and when an input is accepted, so that
 * the next input uses other positions.
 */
public enum class AleaShuffle {
    /**
     * Fixed layout. **It does not protect against video-based keystroke inference**, because finger
     * positions map directly to keys.
     */
    Never,

    /**
     * New positions every time the keyboard is shown. While it stays visible, a repeated character
     * is a repeated finger position. Long text can be recovered by letter frequency: use [OnEachWord]
     * for it.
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

/** Vibration on key presses. It is never different between keys, so it reveals nothing. */
public enum class AleaHaptics {
    /** No vibration. The default. */
    None,

    /** The same vibration for every key. */
    Uniform,
}

/** Where the reshuffle key is. */
public enum class AleaReshuffleKeyPosition {
    /** Among the fixed keys. */
    Inline,

    /** An icon in a bar above the keys. */
    Top,
}

/** The digits drawn on the keys and read by screen readers. They never change the input. */
public enum class AleaNumerals {
    /** The default digits of the language and region of the app. */
    Automatic,

    /** Always 0 to 9. */
    Latin,
}
