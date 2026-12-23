import Testing
import UIKit
@testable import AleaKeys

@MainActor
struct TopBarTests {
    private let container = UIView(frame: CGRect(x: 0, y: 0, width: 400, height: 400))
    private let window = (UIWindow.self as NSObject.Type).init() as! UIWindow

    init() {
        window.addSubview(container)
    }

    @Test(arguments: [UITraitEnvironmentLayoutDirection.leftToRight, .rightToLeft])
    func theReshuffleKeyIsATrailingIconAboveTheKeys(direction: UITraitEnvironmentLayoutDirection) throws {
        container.traitOverrides.layoutDirection = direction
        let keyboard = AleaKeyboard(config: AleaConfig(profile: .message, reshuffleKeyPosition: .top))
        var events: [AleaEvent] = []
        keyboard.startSecureEntry(in: container) { _ in }
        keyboard.onEvent = { events.append($0) }
        func frame(_ label: String) throws -> CGRect {
            container.layoutIfNeeded()
            let key = try keyView(label, in: container)
            return key.convert(key.bounds, to: container)
        }
        let initial = try frame("Shuffle keys")

        #expect(initial.size == CGSize(width: 44, height: 44))
        #expect(direction == .leftToRight ? initial.maxX == 394 : initial.minX == 6)
        #expect(try keyView("Shuffle keys", in: container).backgroundColor == nil)
        #expect(try keyView("Send", in: container).backgroundColor != nil)
        #expect(try initial.maxY < frame("q").minY)

        for page in ["Digits", "Symbols", "Letters"] {
            try tap(page, in: container)
            #expect(try frame("Shuffle keys") == initial)
        }
        events = []
        try tap("Shuffle keys", in: container)
        #expect(events == [.reshuffled])
    }
}
