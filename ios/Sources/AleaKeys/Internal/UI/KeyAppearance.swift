import UIKit

extension Key {
    /// Text drawn on the key, or `nil` if it has an icon.
    func label(shift: ShiftState, numerals: Numerals) -> String? {
        switch role {
        case .character: numerals.localize(shift == .off ? display : shiftedDisplay)
        case .pageSwitch: shift == .off ? display : shiftedDisplay
        default: nil
        }
    }

    /// Size of the label relative to the one of the theme. Words do not fit in a key at full size.
    var labelScale: CGFloat { role == .pageSwitch ? 0.6 : 1 }

    func symbolName(shift: ShiftState) -> String? {
        switch role {
        case .character, .pageSwitch: nil
        case .space: "space"
        case .newline: "return"
        case .shift: shift == .locked ? "capslock" : "shift"
        case .delete: "delete.left"
        case .confirm: "checkmark"
        case .send: "paperplane.fill"
        case .reshuffle: "shuffle"
        }
    }

    /// Label for screen readers.
    ///
    /// Screen reader announcements reveal the keys audibly. This is an accepted trade-off: without
    /// labels the keyboard would be unusable with VoiceOver.
    func accessibilityLabel(shift: ShiftState, numerals: Numerals) -> String? {
        switch role {
        case .character: label(shift: shift, numerals: numerals)
        case .space: String(localized: "Space", bundle: .module)
        case .newline: String(localized: "New line", bundle: .module)
        case .shift:
            switch shift {
            case .off: String(localized: "Shift", bundle: .module)
            case .once: String(localized: "Shift on", bundle: .module)
            case .locked: String(localized: "Caps lock on", bundle: .module)
            }
        case .pageSwitch:
            switch page! {
            case .letters: String(localized: "Letters", bundle: .module)
            case .digits: String(localized: "Digits", bundle: .module)
            case .symbols: String(localized: "Symbols", bundle: .module)
            }
        case .delete: String(localized: "Delete", bundle: .module)
        case .confirm: String(localized: "Confirm", bundle: .module)
        case .send: String(localized: "Send", bundle: .module)
        case .reshuffle: String(localized: "Shuffle keys", bundle: .module)
        }
    }

    /// Whether the position of the key can be random, so that its icon says something about the layout.
    var canMove: Bool {
        switch role {
        case .delete, .confirm, .send, .reshuffle: false
        case .character, .space, .newline, .shift, .pageSwitch: true
        }
    }
}

extension AleaTheme {
    func color(_ color: KeyPath<AleaColors, UIColor>) -> UIColor {
        let light = lightColors[keyPath: color]
        let dark = darkColors[keyPath: color]
        return UIColor { $0.userInterfaceStyle == .dark ? dark : light }
    }
}
