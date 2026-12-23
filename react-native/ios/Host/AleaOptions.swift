import AleaKeys
import UIKit

/// The name of the value that is not valid.
struct InvalidOption: Error {
    let name: String
}

/// The values given from JavaScript. The others keep the defaults of the native library.
struct AleaOptions {
    let config: AleaConfig
    let length: ClosedRange<Int>?

    /// The native buffer reserves the memory for the longest input at once.
    private static let maximumLength = 65_536

    /// Throws if a value is not valid, instead of using a default that could be less secure.
    init(_ options: Any?) throws(InvalidOption) {
        var options = try Values(options, name: "options")
        config = try options.map("config").map(Self.config) ?? AleaConfig()
        if var length = try options.map("length") {
            guard let min = try length.int("min"), let max = try length.int("max"), min >= 1, min <= max,
                  max <= Self.maximumLength else {
                throw InvalidOption(name: "length")
            }
            try length.finish()
            self.length = min...max
        } else {
            length = nil
        }
        try options.finish()
    }

    private static func config(_ values: Values) throws(InvalidOption) -> AleaConfig {
        var values = values
        let profile = try values.choice("profile", ["pin": AleaProfile.pin, "password": .password, "message": .message])
        var config = AleaConfig(profile: profile ?? .pin)
        try set(&config.layout, values.choice("layout", ["numeric": .numeric, "alphanumeric": .alphanumeric]))
        try set(&config.shuffle, values.choice("shuffle", [
            "never": .never, "onShow": .onShow, "onEachWord": .onEachWord, "onEachKeystroke": .onEachKeystroke,
        ]))
        try set(&config.shuffleModifierKeys, values.bool("shuffleModifierKeys"))
        try set(&config.showSpaceKey, values.bool("showSpaceKey"))
        try set(&config.shuffleSpace, values.bool("shuffleSpace"))
        try set(&config.showNewlineKey, values.bool("showNewlineKey"))
        try set(&config.showReshuffleKey, values.bool("showReshuffleKey"))
        try set(&config.actionKey, values.choice("actionKey", ["confirm": .confirm, "send": .send]))
        try set(&config.haptics, values.choice("haptics", ["none": .none, "uniform": .uniform]))
        try set(&config.blockScreenCapture, values.bool("blockScreenCapture"))
        try set(&config.reshuffleKeyPosition, values.choice("reshuffleKeyPosition", ["inline": .inline, "top": .top]))
        try set(&config.numerals, values.choice("numerals", ["automatic": .automatic, "latin": .latin]))
        if var theme = try values.map("theme") {
            try set(&config.theme.lightColors, theme.map("lightColors")
                .map { values throws(InvalidOption) in try colors(values, base: config.theme.lightColors) })
            try set(&config.theme.darkColors, theme.map("darkColors")
                .map { values throws(InvalidOption) in try colors(values, base: config.theme.darkColors) })
            try set(&config.theme.font, theme.size("labelSize").map { .systemFont(ofSize: $0) })
            try set(&config.theme.keyHeight, theme.size("keyHeight"))
            try set(&config.theme.keySpacing, theme.size("keySpacing", allowsZero: true))
            try set(&config.theme.cornerRadius, theme.size("cornerRadius", allowsZero: true))
            try theme.finish()
        }
        try values.finish()
        return config
    }

    private static func colors(_ values: Values, base: AleaColors) throws(InvalidOption) -> AleaColors {
        var (values, colors) = (values, base)
        try set(&colors.background, values.color("background"))
        try set(&colors.key, values.color("key"))
        try set(&colors.label, values.color("label"))
        try values.finish()
        return colors
    }

    private static func set<Value>(_ target: inout Value, _ value: Value?) {
        if let value { target = value }
    }
}

/// Reads typed values. `nil` means that the value was not given.
private struct Values {
    /// Larger than any screen.
    private static let maximumSize = 1_000.0

    private let name: String
    private var values: [String: Any]

    init(_ values: Any?, name: String) throws(InvalidOption) {
        guard let values = values as? [String: Any] else { throw InvalidOption(name: name) }
        self.values = values
        self.name = name
    }

    mutating func map(_ key: String) throws(InvalidOption) -> Values? {
        guard let value = values.removeValue(forKey: key) else { return nil }
        return try Values(value, name: "\(name).\(key)")
    }

    mutating func choice<Value>(_ key: String, _ choices: [String: Value]) throws(InvalidOption) -> Value? {
        guard let value = values.removeValue(forKey: key) else { return nil }
        guard let text = value as? String, let choice = choices[text] else { throw invalid(key) }
        return choice
    }

    mutating func bool(_ key: String) throws(InvalidOption) -> Bool? {
        guard let value = values.removeValue(forKey: key) else { return nil }
        guard let number = value as? NSNumber, number.isBool else { throw invalid(key) }
        return number.boolValue
    }

    mutating func int(_ key: String) throws(InvalidOption) -> Int? {
        try number(key) { $0 >= 0 && $0 <= Double(Int32.max) && $0.rounded() == $0 }.map { Int($0) }
    }

    mutating func size(_ key: String, allowsZero: Bool = false) throws(InvalidOption) -> CGFloat? {
        try number(key) { $0 <= Self.maximumSize && ($0 > 0 || (allowsZero && $0 == 0)) }.map { CGFloat($0) }
    }

    /// ARGB, as an unsigned number.
    mutating func color(_ key: String) throws(InvalidOption) -> UIColor? {
        guard let value = try number(key, where: { $0 >= 0 && $0 <= Double(UInt32.max) && $0.rounded() == $0 }) else {
            return nil
        }
        let argb = UInt32(value)
        func component(_ shift: UInt32) -> CGFloat { CGFloat((argb >> shift) & 0xFF) / 255 }
        return UIColor(red: component(16), green: component(8), blue: component(0), alpha: component(24))
    }

    /// Must be called at the end: a name that nobody read is a mistake.
    func finish() throws(InvalidOption) {
        if let key = values.keys.first { throw invalid(key) }
    }

    private mutating func number(_ key: String, where isValid: (Double) -> Bool) throws(InvalidOption) -> Double? {
        guard let value = values.removeValue(forKey: key) else { return nil }
        guard let number = value as? NSNumber, !number.isBool, isValid(number.doubleValue) else { throw invalid(key) }
        return number.doubleValue
    }

    private func invalid(_ key: String) -> InvalidOption {
        InvalidOption(name: "\(name).\(key)")
    }
}

private extension NSNumber {
    var isBool: Bool { CFGetTypeID(self) == CFBooleanGetTypeID() }
}
