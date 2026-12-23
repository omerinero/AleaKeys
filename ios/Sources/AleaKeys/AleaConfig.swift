/// Keyboard configuration. The defaults come from `profile`.
public struct AleaConfig: Sendable {
    /// The kind of input. It sets the defaults of the other properties.
    public let profile: AleaProfile
    /// The keys shown. Default: `numeric` for `pin`, `alphanumeric` otherwise.
    public var layout: AleaLayout
    /// When the keys move to new positions. Default: `onShow`.
    public var shuffle: AleaShuffle
    /// Places shift and the page keys randomly among the characters. When `false`, a video reveals
    /// when uppercase letters or symbols are used.
    public var shuffleModifierKeys: Bool
    /// Alphanumeric layout only.
    public var showSpaceKey: Bool
    /// Makes space a normal-sized key placed randomly among the characters. When `false`, the fixed
    /// space bar reveals the length of every word.
    public var shuffleSpace: Bool
    /// Alphanumeric layout only. Hide it for single-line fields.
    public var showNewlineKey: Bool
    /// Adds a key, in a fixed position, that lets the user reshuffle manually. It is never shown with
    /// `AleaShuffle.never`.
    public var showReshuffleKey: Bool
    /// The key that finishes the input. Default: `send` for `message`, `confirm` otherwise.
    public var actionKey: AleaActionKey
    /// Vibration on key presses. Default: `none`.
    public var haptics: AleaHaptics
    /// Hides the key labels while the screen is being recorded or mirrored.
    ///
    /// iOS has no public API to prevent screenshots, so those are not blocked.
    public var blockScreenCapture: Bool
    /// Colors, font, and sizes.
    public var theme: AleaTheme
    /// Where the reshuffle key is, if `showReshuffleKey` shows it. Default: `inline`.
    public var reshuffleKeyPosition: AleaReshuffleKeyPosition
    /// How digits are drawn. The input is always ASCII. Default: `automatic`.
    public var numerals: AleaNumerals

    /// Arguments left as `nil` take the value of `profile`.
    public init(
        profile: AleaProfile = .pin,
        layout: AleaLayout? = nil,
        shuffle: AleaShuffle = .onShow,
        shuffleModifierKeys: Bool? = nil,
        showSpaceKey: Bool? = nil,
        shuffleSpace: Bool = false,
        showNewlineKey: Bool? = nil,
        showReshuffleKey: Bool? = nil,
        actionKey: AleaActionKey? = nil,
        haptics: AleaHaptics = .none,
        blockScreenCapture: Bool = true,
        theme: AleaTheme = AleaTheme(),
        reshuffleKeyPosition: AleaReshuffleKeyPosition = .inline,
        numerals: AleaNumerals = .automatic
    ) {
        self.profile = profile
        self.layout = layout ?? (profile == .pin ? .numeric : .alphanumeric)
        self.shuffle = shuffle
        self.shuffleModifierKeys = shuffleModifierKeys ?? (profile == .password)
        self.showSpaceKey = showSpaceKey ?? (profile == .message)
        self.shuffleSpace = shuffleSpace
        self.showNewlineKey = showNewlineKey ?? (profile == .message)
        self.showReshuffleKey = showReshuffleKey ?? (profile != .pin)
        self.actionKey = actionKey ?? (profile == .message ? .send : .confirm)
        self.haptics = haptics
        self.blockScreenCapture = blockScreenCapture
        self.theme = theme
        self.reshuffleKeyPosition = reshuffleKeyPosition
        self.numerals = numerals
    }
}

/// The set of keys.
public enum AleaLayout: Sendable {
    /// Digits 0 to 9.
    case numeric
    /// Latin letters, digits and symbols, in pages.
    case alphanumeric
}

/// When the keys move to new positions.
///
/// Except with `never`, changing pages also shuffles the new page, and the keys move after every
/// accepted input, so the next one does not use the same positions.
public enum AleaShuffle: Sendable, CaseIterable {
    /// Fixed layout. **It does not protect against video-based keystroke inference**, because finger
    /// positions map directly to keys.
    case never
    /// New positions every time the keyboard is shown and after every accepted input. Within an input,
    /// a repeated character is a repeated finger position. Long text can be recovered by letter
    /// frequency: use `onEachWord` for it.
    case onShow
    /// Like `onShow`, and also after every space or new line.
    case onEachWord
    /// New positions when the keyboard is shown and after every key press. The most protective option.
    case onEachKeystroke
}

/// The key that finishes the input. It stays in a fixed position.
public enum AleaActionKey: Sendable {
    /// Sends `AleaEvent.confirmed`. In field mode it also hides the keyboard.
    case confirm
    /// Sends `AleaEvent.sendRequested` and keeps the keyboard open.
    case send
}

/// Vibration on key presses. It is never different between keys, so it reveals nothing.
public enum AleaHaptics: Sendable {
    /// No vibration. The default.
    case none
    /// The same vibration for every key.
    case uniform
}

/// Where the reshuffle key is.
public enum AleaReshuffleKeyPosition: Sendable {
    /// Among the keys that do not move.
    case inline
    /// An icon in a bar above the keys.
    case top
}

/// How digits are drawn. Only the labels change: the input is always ASCII.
public enum AleaNumerals: Sendable {
    /// The default digits of the locale, such as ٠١٢٣ in Egypt.
    case automatic
    /// Always 0 to 9.
    case latin
}
