import Testing
@testable import AleaKeys

/// The default values must be the ones in `test-resources/defaults.json`, which both platforms test.
struct ApiDefaultsTests {
    /// One value, or one for each profile.
    private enum Default: Decodable {
        case value(String)
        case profiles([String: String])

        init(from decoder: any Decoder) throws {
            let container = try decoder.singleValueContainer()
            self = if let values = try? container.decode([String: Scalar].self) {
                .profiles(values.mapValues(\.text))
            } else {
                .value(try container.decode(Scalar.self).text)
            }
        }
    }

    private struct Scalar: Decodable {
        let text: String

        init(from decoder: any Decoder) throws {
            let container = try decoder.singleValueContainer()
            text = if let value = try? container.decode(Bool.self) {
                "\(value)"
            } else if let value = try? container.decode(Int.self) {
                "\(value)"
            } else {
                try container.decode(String.self)
            }
        }
    }

    private let spec: [String: [String: Default]]

    init() throws {
        spec = try readTestResource("defaults.json")
    }

    @Test(arguments: AleaProfile.allCases)
    func configurationDefaultsMatchTheSpec(profile: AleaProfile) throws {
        let config = AleaConfig(profile: profile)
        let values = [
            "profile": "\(AleaConfig().profile)",
            "layout": "\(config.layout)",
            "shuffle": "\(config.shuffle)",
            "shuffleModifierKeys": "\(config.shuffleModifierKeys)",
            "showSpaceKey": "\(config.showSpaceKey)",
            "shuffleSpace": "\(config.shuffleSpace)",
            "showNewlineKey": "\(config.showNewlineKey)",
            "showReshuffleKey": "\(config.showReshuffleKey)",
            "actionKey": "\(config.actionKey)",
            "haptics": "\(config.haptics)",
            "blockScreenCapture": "\(config.blockScreenCapture)",
            "reshuffleKeyPosition": "\(config.reshuffleKeyPosition)",
            "numerals": "\(config.numerals)",
        ]
        #expect(try defaults(of: "AleaConfig", for: profile) == values)
    }

    @Test(arguments: AleaProfile.allCases)
    func defaultLengthsMatchTheSpec(profile: AleaProfile) throws {
        #expect(try defaults(of: "AleaProfile", for: profile) == ["defaultLength": "\(profile.defaultLength)"])
    }

    @Test func themeDefaultsMatchTheSpec() throws {
        let theme = AleaTheme()
        let values = [
            "labelSize": theme.font.pointSize,
            "keyHeight": theme.keyHeight,
            "keySpacing": theme.keySpacing,
            "cornerRadius": theme.cornerRadius,
        ]
        #expect(try defaults(of: "AleaTheme") == values.mapValues { "\(Int($0))" })
    }

    @Test func deleteRepeatMatchesTheSpec() throws {
        let values = [
            "delayMilliseconds": "\(DeleteRepeat.delayMilliseconds)",
            "intervalMilliseconds": "\(DeleteRepeat.intervalMilliseconds)",
        ]
        #expect(try defaults(of: "DeleteRepeat") == values)
    }

    private func defaults(of type: String, for profile: AleaProfile = .pin) throws -> [String: String] {
        try #require(spec[type]).compactMapValues { value in
            switch value {
            case .value(let text): text
            case .profiles(let values): values["\(profile)"]
            }
        }
    }
}
