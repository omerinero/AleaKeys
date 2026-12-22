import Foundation
import Testing
@testable import AleaKeys

struct LocalizationTests {
    private struct Catalog: Decodable {
        struct Entry: Decodable {
            struct Localization: Decodable {
                struct Unit: Decodable {
                    let state: String
                    let value: String
                }

                let stringUnit: Unit
            }

            let localizations: [String: Localization]
        }

        let strings: [String: Entry]
    }

    static let locales = [
        "ar", "ca", "de", "es", "fr", "hi", "it", "ja", "ko", "nl", "pl", "pt", "ru", "tr", "uk", "zh-Hans",
    ]

    @Test func noLocaleMissesAString() throws {
        let root = URL(filePath: #filePath).appending(path: "../../..").standardized
        let file = root.appending(path: "Sources/AleaKeys/Resources/Localizable.xcstrings")
        let strings = try JSONDecoder().decode(Catalog.self, from: Data(contentsOf: file)).strings
        #expect(strings.count == 14)
        for (key, entry) in strings {
            #expect(entry.localizations.keys.sorted() == Self.locales, "\(key)")
            for (locale, localization) in entry.localizations {
                let unit = localization.stringUnit
                #expect(unit.state == "translated" && !unit.value.isEmpty, "\(key), \(locale)")
                #expect(arguments(of: unit.value) == arguments(of: key), "\(key), \(locale)")
            }
        }
    }

    @Test(arguments: locales)
    func everyLocaleIsPackaged(locale: String) throws {
        let path = try #require(Bundle.module.path(forResource: locale, ofType: "lproj"))
        let bundle = try #require(Bundle(path: path))
        for key in ["Shuffle keys", "Incorrect. %@"] {
            #expect(bundle.localizedString(forKey: key, value: "", table: nil) != "", "\(key)")
        }
        let format = bundle.localizedString(forKey: "%lld of %lld characters entered", value: "", table: nil)
        let text = String(format: format, locale: Locale(identifier: "en"), 4, 6)
        #expect(text.contains("4") && text.contains("6"))
    }

    private func arguments(of text: String) -> Int {
        text.split(separator: "%", omittingEmptySubsequences: false).count - 1
    }
}
