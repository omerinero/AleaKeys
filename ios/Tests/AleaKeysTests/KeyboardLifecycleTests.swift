import Testing
import UIKit
@testable import AleaKeys

@MainActor
struct KeyboardLifecycleTests {
    private let container = UIView(frame: CGRect(x: 0, y: 0, width: 400, height: 300))
    // The other initializers are deprecated or need a scene, which only exists inside an app.
    private let window = (UIWindow.self as NSObject.Type).init() as! UIWindow

    init() {
        window.addSubview(container)
    }

    @Test func leavingTheWindowWipesTheInputAndReportsIt() throws {
        let keyboard = AleaKeyboard()
        var submitted: AleaSecureBuffer?
        var lengths: [Int] = []
        keyboard.onEvent = { if case .inputChanged(let length) = $0 { lengths.append(length) } }
        keyboard.startSecureEntry(in: container) { submitted = $0 }
        for digit in 1...4 { try tap(String(digit), in: container) }
        try tap("Confirm", in: container)
        try tap("5", in: container)
        let buffer = try #require(submitted)
        #expect(buffer.count == 4)

        container.removeFromSuperview()

        #expect(buffer.rawStorage.allSatisfy { $0 == 0 })
        #expect(lengths == [1, 2, 3, 4, 0, 1, 0])
    }

    @Test func fixedKeysStayInPlaceWhenThePageChanges() throws {
        let keyboard = AleaKeyboard(config: AleaConfig(profile: .message))
        keyboard.startSecureEntry(in: container) { _ in }
        func frames() throws -> [CGRect] {
            container.layoutIfNeeded()
            return try ["Shuffle keys", "Space", "Delete", "Send"].map { label in
                let key = try keyView(label, in: container)
                return key.convert(key.bounds, to: container)
            }
        }
        let initial = try frames()
        #expect(initial.allSatisfy { $0.width > 0 && $0.height > 0 && container.bounds.contains($0) })

        for page in ["Digits", "Symbols", "Letters", "Symbols", "Digits", "Letters"] {
            try tap(page, in: container)
            for (frame, expected) in zip(try frames(), initial) {
                #expect(abs(frame.midX - expected.midX) < 0.01 && abs(frame.midY - expected.midY) < 0.01)
            }
        }
    }

    @Test(arguments: [UITraitEnvironmentLayoutDirection.leftToRight, .rightToLeft])
    func deleteIsLeadingAndConfirmIsTrailing(direction: UITraitEnvironmentLayoutDirection) throws {
        container.traitOverrides.layoutDirection = direction
        let keyboard = AleaKeyboard()
        keyboard.startSecureEntry(in: container) { _ in }
        container.layoutIfNeeded()

        let delete = try keyView("Delete", in: container)
        let confirm = try keyView("Confirm", in: container)
        let deleteX = delete.convert(delete.bounds, to: container).midX
        let confirmX = confirm.convert(confirm.bounds, to: container).midX

        #expect((deleteX < confirmX) == (direction == .leftToRight))
    }
}
