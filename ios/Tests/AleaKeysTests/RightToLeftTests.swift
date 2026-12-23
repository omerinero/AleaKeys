import Testing
import UIKit
@testable import AleaKeys

@MainActor
struct RightToLeftTests {
    /// Parentheses and brackets are mirrored in right-to-left text, but the key writes the same.
    @Test func symbolsLookTheSame() throws {
        let window = (UIWindow.self as NSObject.Type).init() as! UIWindow
        let container = UIView(frame: CGRect(x: 0, y: 0, width: 400, height: 400))
        window.addSubview(container)
        let keyboard = AleaKeyboard(config: AleaConfig(profile: .password, shuffle: .never))
        keyboard.startSecureEntry(in: container) { _ in }
        func draw(_ label: String) throws -> Data {
            container.layoutIfNeeded()
            let key = try keyView(label, in: container)
            return UIGraphicsImageRenderer(size: key.bounds.size).pngData { key.layer.render(in: $0.cgContext) }
        }

        let pageKey = try draw("Symbols")
        container.traitOverrides.layoutDirection = .rightToLeft
        #expect(try draw("Symbols") == pageKey)
        try tap("Symbols", in: container)

        let labels = ["(", ")", "[", "<"]
        let images = try labels.map(draw)
        container.traitOverrides.layoutDirection = .leftToRight
        for (label, image) in zip(labels, images) {
            #expect(try draw(label) == image, "\(label)")
        }
        #expect(images[0] != images[1])
    }
}
