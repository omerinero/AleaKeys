import Testing
import UIKit
@testable import AleaKeys

/// Holds the keys of a real keyboard view.
@MainActor
struct HoldDeleteTests {
    private let container = UIView(frame: CGRect(x: 0, y: 0, width: 400, height: 300))
    private let window = (UIWindow.self as NSObject.Type).init() as! UIWindow
    private let keyboard = AleaKeyboard(config: AleaConfig(profile: .password))
    private let lengths = Recorder()

    private final class Recorder {
        var values: [Int] = []
    }

    init() throws {
        window.addSubview(container)
        keyboard.onEvent = { [lengths] in if case .inputChanged(let length) = $0 { lengths.values.append(length) } }
        keyboard.startSecureEntry(in: container, length: 1...9) { _ in }
        for key in ["a", "b", "c", "d"] { try tap(key, in: container) }
        lengths.values = []
    }

    @Test func holdingDeleteRepeatsItUntilItIsLifted() throws {
        let delete = try keyView("Delete", in: container)
        #expect(delete.touchDown(pointer: 0))
        #expect(delete.touchHeld(isInside: true))
        #expect(delete.touchHeld(isInside: true))
        delete.touchUp(isInside: true)
        #expect(lengths.values == [3, 2])

        #expect(!delete.touchHeld(isInside: true))
        try tap("Delete", in: container)
        #expect(lengths.values == [3, 2, 1])
    }

    @Test func movingAwayStopsIt() throws {
        let delete = try keyView("Delete", in: container)
        #expect(delete.touchDown(pointer: 0))
        #expect(delete.touchHeld(isInside: true))
        #expect(!delete.touchHeld(isInside: false))
        delete.touchUp(isInside: false)
        #expect(lengths.values == [3])
    }

    @Test func cancellingStopsIt() throws {
        let delete = try keyView("Delete", in: container)
        #expect(delete.touchDown(pointer: 0))
        #expect(delete.touchHeld(isInside: true))
        delete.touchCancelled()
        #expect(!delete.touchHeld(isInside: true))
        #expect(lengths.values == [3])
    }

    @Test func otherKeysDoNotRepeat() throws {
        let key = try keyView("a", in: container)
        #expect(key.touchDown(pointer: 0))
        #expect(!key.touchHeld(isInside: true))
        key.touchUp(isInside: true)
        #expect(lengths.values == [5])
    }

    /// The page of digits has fewer keys, so the view is removed. In the one of symbols it is reused.
    @Test(arguments: [("Digits", "1"), ("Symbols", "$")])
    func aViewThatNoLongerShowsDeletePressesNothing(page: String, key: String) throws {
        let delete = try keyView("Delete", in: container)
        #expect(delete.touchDown(pointer: 0))
        #expect(delete.touchHeld(isInside: true))
        // A screen reader changes the page during the touch.
        #expect(try keyView(page, in: container).accessibilityActivate())
        #expect(page == "Digits" ? delete.superview == nil : delete.accessibilityLabel != "Delete")
        #expect(!delete.touchHeld(isInside: true))
        delete.touchUp(isInside: true)
        #expect(lengths.values == [3])
        // The keyboard still works.
        try tap(key, in: container)
        #expect(lengths.values == [3, 4])
    }

    @Test func leavingTheWindowStopsIt() throws {
        let delete = try keyView("Delete", in: container)
        #expect(delete.touchDown(pointer: 0))
        #expect(delete.touchHeld(isInside: true))
        container.removeFromSuperview()
        #expect(!delete.touchHeld(isInside: true))
        #expect(lengths.values == [3, 0])
        window.addSubview(container)
        try tap("a", in: container)
        #expect(lengths.values == [3, 0, 1])
    }
}
