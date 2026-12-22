import SwiftUI
import Testing
import UIKit
@testable import AleaKeys
@testable import AleaKeysSwiftUI

@MainActor
struct PinIndicatorTests {
    @Test func theLengthIsClamped() {
        let indicator = AleaPinIndicatorView(capacity: 4)
        #expect(indicator.length == 0)
        for (length, expected) in [(3, 3), (9, 4), (-1, 0)] {
            indicator.length = length
            #expect(indicator.length == expected)
        }
    }

    @Test func theSizeIsIntrinsic() {
        #expect(AleaPinIndicatorView(capacity: 1).intrinsicContentSize == CGSize(width: 14, height: 14))
        #expect(AleaPinIndicatorView(capacity: 6).intrinsicContentSize == CGSize(width: 164, height: 14))
    }

    @Test func itIsOneElementThatReadsTheLength() {
        let indicator = AleaPinIndicatorView(capacity: 6)
        indicator.length = 4
        #expect(indicator.isAccessibilityElement)
        #expect(indicator.accessibilityTraits == .staticText)
        #expect(indicator.accessibilityLabel == "4 of 6 characters entered")
        indicator.isError = true
        #expect(indicator.accessibilityLabel == "Incorrect. 4 of 6 characters entered")
        indicator.isError = false
        #expect(indicator.accessibilityLabel == "4 of 6 characters entered")
    }

    @Test(arguments: [UIUserInterfaceStyle.light, .dark])
    func filledDotsAreSolidAndEmptyOnesAreOutlined(style: UIUserInterfaceStyle) {
        let indicator = AleaPinIndicatorView(capacity: 2)
        let window = (UIWindow.self as NSObject.Type).init() as! UIWindow
        window.addSubview(indicator)
        indicator.traitOverrides.userInterfaceStyle = style
        indicator.updateTraitsIfNeeded()
        indicator.frame.size = indicator.intrinsicContentSize
        indicator.length = 1
        let label: [CGFloat] = style == .dark ? [1, 1, 1, 1] : [0, 0, 0, 1]

        var image = render(indicator)
        #expect(color(of: image, x: 7) == label)
        #expect(color(of: image, x: 37)[3] == 0)
        #expect(color(of: image, x: 30.75)[3] > 0.5)

        indicator.isError = true
        image = render(indicator)
        let error = color(of: image, x: 7)
        #expect(error[0] > 0.8 && error[1] < 0.45 && error[2] < 0.45)
    }

    @Test func dotsFillInTheLayoutDirection() {
        let indicator = AleaPinIndicatorView(capacity: 2)
        let window = (UIWindow.self as NSObject.Type).init() as! UIWindow
        window.addSubview(indicator)
        indicator.traitOverrides.layoutDirection = .rightToLeft
        indicator.updateTraitsIfNeeded()
        indicator.frame.size = indicator.intrinsicContentSize
        indicator.length = 1

        let image = render(indicator)
        #expect(color(of: image, x: 7)[3] == 0)
        #expect(color(of: image, x: 37)[3] == 1)
    }

    @Test func onlyANewErrorShakes() {
        let window = (UIWindow.self as NSObject.Type).init() as! UIWindow
        let indicator = AleaPinIndicatorView(capacity: 4)
        indicator.isError = true
        window.addSubview(indicator)
        #expect(indicator.layer.animationKeys() == nil)

        indicator.isError = false
        indicator.isError = true
        #expect((indicator.layer.animationKeys() != nil) == !UIAccessibility.isReduceMotionEnabled)
        indicator.isError = false
        #expect(indicator.layer.animationKeys() == nil)
        indicator.isError = true
        indicator.layer.removeAllAnimations()
        indicator.isError = true
        #expect(indicator.layer.animationKeys() == nil)
    }

    @Test func changingTheCapacityOrTheColorsReplacesTheView() {
        let container = UIView()
        let coordinator = PinIndicatorView.Coordinator(capacity: 4, theme: AleaTheme())
        coordinator.show(in: container)
        let initial = coordinator.indicator
        coordinator.use(capacity: 4, theme: AleaTheme(), in: container)
        #expect(coordinator.indicator === initial)

        coordinator.use(capacity: 6, theme: AleaTheme(), in: container)
        #expect(container.subviews == [coordinator.indicator])
        #expect(coordinator.indicator.capacity == 6)

        let colors = AleaColors(background: .black, key: .gray, label: .green)
        coordinator.use(capacity: 6, theme: AleaTheme(darkColors: colors), in: container)
        #expect(container.subviews == [coordinator.indicator])
    }

    @Test func theSwiftUIViewHasTheSameSize() {
        let host = UIHostingController(rootView: AleaPinIndicator(length: 2, capacity: 6))
        #expect(host.sizeThatFits(in: CGSize(width: 400, height: 400)) == CGSize(width: 164, height: 14))
    }

    private func render(_ view: UIView) -> UIImage {
        let format = UIGraphicsImageRendererFormat()
        format.scale = 4
        format.preferredRange = .standard
        return UIGraphicsImageRenderer(size: view.bounds.size, format: format).image { context in
            view.traitCollection.performAsCurrent { view.draw(view.bounds) }
        }
    }

    /// Color at half the height of the image, as RGBA from 0 to 1.
    private func color(of image: UIImage, x: CGFloat) -> [CGFloat] {
        var pixel: [UInt8] = [0, 0, 0, 0]
        let context = CGContext(
            data: &pixel, width: 1, height: 1, bitsPerComponent: 8, bytesPerRow: 4,
            space: CGColorSpace(name: CGColorSpace.sRGB)!, bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
        )!
        let scale = image.scale
        context.draw(
            image.cgImage!,
            in: CGRect(
                x: -x * scale, y: -image.size.height * scale / 2,
                width: image.size.width * scale, height: image.size.height * scale
            )
        )
        return pixel.map { CGFloat($0) / 255 }
    }
}
