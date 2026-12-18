import Testing
import UIKit
@testable import AleaKeys

/// Drives the tracking of the keys like UIKit does: a control whose `beginTracking` returns `false`
/// gets no more events from that finger. Uses the policy that moves the keys after every press, when a
/// second finger is most dangerous.
@MainActor
struct MultiTouchTests {
    private let container = UIView()
    private let keyboard = AleaKeyboard(config: AleaConfig(shuffle: .onEachKeystroke))

    @Test func aSecondFingerIsIgnoredWhileAKeyIsPressed() throws {
        var lengths: [Int] = []
        keyboard.onEvent = { if case .inputChanged(let length) = $0 { lengths.append(length) } }
        keyboard.startSecureEntry(in: container, length: 1...6) { _ in }
        let (first, second) = (try keyView("1", in: container), try keyView("2", in: container))
        let fingers = [UITouch(), UITouch(), UITouch()]

        #expect(first.beginTracking(fingers[0], with: nil))
        #expect(!second.beginTracking(fingers[1], with: nil))
        #expect(!first.beginTracking(fingers[2], with: nil))
        first.touchUp(isInside: true)
        #expect(lengths == [1])

        // Once the first finger is lifted, any key can be pressed again.
        #expect(second.beginTracking(fingers[1], with: nil))
        second.cancelTracking(with: nil)
        #expect(first.beginTracking(fingers[0], with: nil))
        #expect(lengths == [1])
    }

    @Test func aTapIsIgnoredIfTheKeysMovedDuringIt() throws {
        var lengths: [Int] = []
        keyboard.onEvent = { if case .inputChanged(let length) = $0 { lengths.append(length) } }
        keyboard.startSecureEntry(in: container, length: 1...6) { _ in }
        let pressed = try keyView("1", in: container)

        #expect(pressed.touchDown(pointer: 0))
        while pressed.accessibilityLabel == "1" { keyboard.reshuffle() }
        pressed.touchUp(isInside: true)
        #expect(lengths.isEmpty)

        // The next tap on the same place works.
        #expect(pressed.touchDown(pointer: 0))
        pressed.touchUp(isInside: true)
        #expect(lengths == [1])
    }

    @Test func screenReadersPressKeysWithoutTouchingThem() throws {
        var lengths: [Int] = []
        keyboard.onEvent = { if case .inputChanged(let length) = $0 { lengths.append(length) } }
        keyboard.startSecureEntry(in: container, length: 1...6) { _ in }
        #expect(try keyView("1", in: container).accessibilityActivate())
        #expect(lengths == [1])
    }
}
