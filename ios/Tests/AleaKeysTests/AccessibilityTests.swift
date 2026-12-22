import Testing
import UIKit
@testable import AleaKeys

/// What a screen reader finds and does. VoiceOver does not run in the simulator.
@MainActor
struct AccessibilityTests {
    private let container = UIView(frame: CGRect(x: 0, y: 0, width: 400, height: 400))
    private let window = (UIWindow.self as NSObject.Type).init() as! UIWindow

    init() {
        window.addSubview(container)
    }

    @Test(arguments: AleaProfile.allCases, [AleaReshuffleKeyPosition.inline, .top])
    func everyKeyIsALabeledElement(profile: AleaProfile, position: AleaReshuffleKeyPosition) throws {
        let keyboard = AleaKeyboard(
            config: AleaConfig(profile: profile, showReshuffleKey: true, reshuffleKeyPosition: position)
        )
        keyboard.startSecureEntry(in: container) { _ in }
        for page in profile == .pin ? [] : ["Digits", "Symbols", "Letters"] {
            #expect(try keyView(page, in: container).accessibilityActivate())
            try checkKeys()
        }
        try checkKeys()
    }

    private func checkKeys() throws {
        container.layoutIfNeeded()
        let keys = keyViews(in: container)
        try #require(!keys.isEmpty)
        for view in keys {
            let label = try #require(view.accessibilityLabel)
            #expect(!label.isEmpty)
            #expect(view.isAccessibilityElement && view.accessibilityTraits == .keyboardKey, "\(label)")
            #expect(view.bounds.width > 0 && view.bounds.height > 0, "\(label)")
            #expect(view.subviews.allSatisfy { !$0.isAccessibilityElement }, "\(label)")
        }
        // Two keys with the same label could not be told apart.
        #expect(Set(keys.map(\.accessibilityLabel)).count == keys.count)
    }

    @Test func activatingEveryKindOfKeyWorks() throws {
        var events: [AleaEvent] = []
        var submitted = ""
        let keyboard = AleaKeyboard(config: AleaConfig(profile: .message))
        keyboard.startSecureEntry(in: container) { submitted = $0.withBytes { $0.text } }
        keyboard.onEvent = { events.append($0) }
        func activate(_ labels: String...) throws {
            for label in labels { #expect(try keyView(label, in: container).accessibilityActivate(), "\(label)") }
        }

        try activate("Shift", "A", "b", "Space", "Shift", "Shift on", "C", "Caps lock on", "New line")
        try activate("Digits", "1", "Symbols", "$", "Letters", "d", "Delete", "Shuffle keys", "Send")

        #expect(submitted == "Ab C\n1$")
        #expect(events.contains(.sendRequested))
        #expect(events.last == .inputChanged(length: 0))
    }

    @Test func digitsAreReadAsTheyAreDrawn() throws {
        let numerals = Numerals(.automatic, locale: Locale(identifier: "ar-EG"))
        let keys = LayoutSpec.layout(.numeric).pages[0].rows.joined()
        let four = try #require(keys.first { $0.id == "4" })
        #expect(four.label(shift: .off, numerals: numerals) == "٤")
        #expect(four.accessibilityLabel(shift: .off, numerals: numerals) == "٤")
        #expect(four.value == Array("4".utf8))
    }

    private func keyViews(in view: UIView) -> [KeyView] {
        view.subviews.flatMap { ($0 as? KeyView).map { [$0] } ?? keyViews(in: $0) }
    }
}
