import AleaKeys
import UIKit

struct InvalidArgument: Error {
    let message: String
}

/// The arguments of `start`. Missing values keep the defaults of the library, and values that are not
/// valid are errors: they never fall back to a default.
struct KeyboardArguments {
    let config: AleaConfig
    let length: ClosedRange<Int>?

    /// The native buffer reserves the memory for the longest input at once.
    private static let maximumLength = 65_536

    init(_ arguments: Any?) throws {
        let values = try Values(arguments, name: "arguments")
        config = try Self.config(values.map("config"))
        length = try values.map("length").map { length in
            guard let min: Int = try length.value("min"), let max: Int = try length.value("max"),
                  min > 0, max >= min, max <= Self.maximumLength
            else { throw InvalidArgument(message: "length must satisfy 1 <= min <= max <= \(Self.maximumLength)") }
            return min...max
        }
    }

    private static func config(_ values: Values?) throws -> AleaConfig {
        guard let values else { return AleaConfig() }
        let profile = try values.option("profile", [
            "pin": AleaProfile.pin, "password": .password, "message": .message,
        ])
        var config = profile.map { AleaConfig(profile: $0) } ?? AleaConfig()
        try values.option("layout", ["numeric": AleaLayout.numeric, "alphanumeric": .alphanumeric])
            .map { config.layout = $0 }
        try values.option("shuffle", [
            "never": AleaShuffle.never, "onShow": .onShow, "onEachWord": .onEachWord,
            "onEachKeystroke": .onEachKeystroke,
        ]).map { config.shuffle = $0 }
        try values.value("shuffleModifierKeys").map { config.shuffleModifierKeys = $0 }
        try values.value("showSpaceKey").map { config.showSpaceKey = $0 }
        try values.value("shuffleSpace").map { config.shuffleSpace = $0 }
        try values.value("showNewlineKey").map { config.showNewlineKey = $0 }
        try values.value("showReshuffleKey").map { config.showReshuffleKey = $0 }
        try values.option("actionKey", ["confirm": AleaActionKey.confirm, "send": .send])
            .map { config.actionKey = $0 }
        try values.option("haptics", ["none": AleaHaptics.none, "uniform": .uniform])
            .map { config.haptics = $0 }
        try values.value("blockScreenCapture").map { config.blockScreenCapture = $0 }
        try values.option("reshuffleKeyPosition", ["inline": AleaReshuffleKeyPosition.inline, "top": .top])
            .map { config.reshuffleKeyPosition = $0 }
        try values.option("numerals", ["automatic": AleaNumerals.automatic, "latin": .latin])
            .map { config.numerals = $0 }
        try values.map("theme").map { try update(&config.theme, with: $0) }
        return config
    }

    private static func update(_ theme: inout AleaTheme, with values: Values) throws {
        try values.map("lightColors").map { try update(&theme.lightColors, with: $0) }
        try values.map("darkColors").map { try update(&theme.darkColors, with: $0) }
        try values.size("labelSize").map { theme.font = .systemFont(ofSize: $0) }
        try values.size("keyHeight").map { theme.keyHeight = $0 }
        try values.size("keySpacing", canBeZero: true).map { theme.keySpacing = $0 }
        try values.size("cornerRadius", canBeZero: true).map { theme.cornerRadius = $0 }
    }

    private static func update(_ colors: inout AleaColors, with values: Values) throws {
        try values.color("background").map { colors.background = $0 }
        try values.color("key").map { colors.key = $0 }
        try values.color("label").map { colors.label = $0 }
    }
}

/// Reads the values of a map. `nil` means that the value was not given.
private struct Values {
    /// Larger than any screen.
    private static let maximumSize = 1_000.0

    private let values: [String: Any]

    init(_ values: Any?, name: String) throws {
        guard let values = values as? [String: Any] else { throw InvalidArgument(message: "\(name) must be a map") }
        self.values = values
    }

    func value<Value>(_ name: String) throws -> Value? {
        guard let value = values[name] else { return nil }
        guard let value = value as? Value else { throw InvalidArgument(message: "\(name) has the wrong type") }
        return value
    }

    func map(_ name: String) throws -> Values? {
        try values[name].map { try Values($0, name: name) }
    }

    func option<Option>(_ name: String, _ options: [String: Option]) throws -> Option? {
        guard let value: String = try value(name) else { return nil }
        guard let option = options[value] else { throw InvalidArgument(message: "\(name) has an unknown value") }
        return option
    }

    func size(_ name: String, canBeZero: Bool = false) throws -> CGFloat? {
        guard let value: Double = try value(name) else { return nil }
        guard value <= Self.maximumSize, value > 0 || canBeZero && value == 0 else {
            throw InvalidArgument(message: "\(name) must be \(canBeZero ? "0 or more" : "greater than 0"), up to \(Self.maximumSize)")
        }
        return value
    }

    /// Colors are ARGB integers.
    func color(_ name: String) throws -> UIColor? {
        guard let value: Int = try value(name) else { return nil }
        guard let argb = UInt32(exactly: value) else { throw InvalidArgument(message: "\(name) is not a color") }
        func component(_ shift: UInt32) -> CGFloat { CGFloat(argb >> shift & 0xFF) / 255 }
        return UIColor(red: component(16), green: component(8), blue: component(0), alpha: component(24))
    }
}
