/// Preset for a kind of input. It only provides defaults: `AleaConfig` can override every value.
public enum AleaProfile: Sendable, CaseIterable {
    /// Numeric keypad for PINs.
    case pin
    /// Printable ASCII without space. Shift and the page keys are shuffled too, so a video does not
    /// reveal when uppercase letters or symbols are used.
    case password
    /// Letters, digits, punctuation, space and new line, meant for field mode. For long messages,
    /// prefer `AleaShuffle.onEachWord` over the default `AleaShuffle.onShow`.
    case message

    /// Accepted input length in secure mode when none is given.
    public var defaultLength: ClosedRange<Int> {
        switch self {
        case .pin: 4...6
        case .password: 1...128
        case .message: 1...4096
        }
    }
}
