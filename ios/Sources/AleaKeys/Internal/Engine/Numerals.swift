import Foundation

/// The digits drawn on the keys. They never change what the keys write.
struct Numerals {
    private let digits: [String]

    init(_ numerals: AleaNumerals, locale: Locale) {
        let latin = (0...9).map(String.init)
        guard numerals == .automatic else {
            digits = latin
            return
        }
        let formatter = NumberFormatter()
        formatter.locale = locale
        let localized = (0...9).map { formatter.string(from: $0 as NSNumber) ?? "" }
        // Some numbering systems, such as the Roman one, have no digits.
        digits = zip(localized, 0...9).allSatisfy(Self.isDigit) ? localized : latin
    }

    /// `text`, or the digit to draw if it is one from 0 to 9.
    func localize(_ text: String) -> String {
        guard text.utf8.count == 1, let digit = Int(text) else { return text }
        return digits[digit]
    }

    private static func isDigit(_ text: String, value: Int) -> Bool {
        let scalars = text.unicodeScalars
        guard scalars.count == 1, let properties = scalars.first?.properties else { return false }
        return properties.numericType == .decimal && properties.numericValue == Double(value)
    }
}
