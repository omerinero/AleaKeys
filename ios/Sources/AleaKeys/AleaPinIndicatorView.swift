import UIKit

/// Shows how many characters of a PIN were entered, as dots. It only knows the length, never the
/// characters: set `length` from `AleaEvent.inputChanged`.
public final class AleaPinIndicatorView: UIView {
    /// The number of dots.
    public let capacity: Int
    /// The number of filled dots, between 0 and `capacity`. Other values are clamped.
    public var length: Int {
        get { filledCount }
        set {
            filledCount = min(max(newValue, 0), capacity)
            update()
        }
    }
    /// Draws the dots in red, and shakes them when it turns `true`, unless the system reduces motion. The
    /// app sets it when the PIN is wrong and clears it, for example, when the user types again.
    public var isError = false {
        didSet {
            update()
            if !isError {
                layer.removeAnimation(forKey: Self.shakeKey)
            } else if !oldValue {
                shake()
            }
        }
    }

    private static let dotSize: CGFloat = 14
    private static let spacing: CGFloat = 16
    private static let outlineWidth: CGFloat = 1.5
    private static let shakeKey = "shake"
    /// The high contrast red of the system, which is readable on the background of the keyboard too.
    private static let errorColor = UIColor {
        $0.userInterfaceStyle == .dark
            ? UIColor(red: 1, green: 0x69 / 255, blue: 0x61 / 255, alpha: 1)
            : UIColor(red: 0xD7 / 255, green: 0, blue: 0x15 / 255, alpha: 1)
    }

    private let theme: AleaTheme
    private var filledCount = 0

    /// - Parameters:
    ///   - capacity: The number of dots. Must be greater than 0.
    ///   - theme: The dots use the color of the labels.
    public init(capacity: Int, theme: AleaTheme = AleaTheme()) {
        precondition(capacity > 0, "Invalid capacity")
        self.capacity = capacity
        self.theme = theme
        super.init(frame: .zero)
        isOpaque = false
        backgroundColor = .clear
        contentMode = .redraw
        isAccessibilityElement = true
        accessibilityTraits = .staticText
        for axis in [NSLayoutConstraint.Axis.horizontal, .vertical] {
            setContentHuggingPriority(.required, for: axis)
            setContentCompressionResistancePriority(.required, for: axis)
        }
        let traits: [UITrait] = [
            UITraitUserInterfaceStyle.self, UITraitAccessibilityContrast.self, UITraitLayoutDirection.self,
        ]
        registerForTraitChanges(traits) { (view: AleaPinIndicatorView, _) in view.setNeedsDisplay() }
        update()
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not supported")
    }

    /// The size of the dots and the space between them.
    public override var intrinsicContentSize: CGSize {
        CGSize(
            width: CGFloat(capacity) * (Self.dotSize + Self.spacing) - Self.spacing,
            height: Self.dotSize
        )
    }

    /// The size of the dots, whatever the proposed one is.
    public override func sizeThatFits(_ size: CGSize) -> CGSize {
        intrinsicContentSize
    }

    /// Draws the dots. They fill in the layout direction.
    public override func draw(_ rect: CGRect) {
        (isError ? Self.errorColor : theme.color(\.label)).set()
        let isRightToLeft = effectiveUserInterfaceLayoutDirection == .rightToLeft
        let size = intrinsicContentSize
        let origin = CGPoint(x: bounds.midX - size.width / 2, y: bounds.midY - size.height / 2)
        for index in 0..<capacity {
            let position = isRightToLeft ? capacity - 1 - index : index
            let x = origin.x + CGFloat(position) * (Self.dotSize + Self.spacing)
            let dot = CGRect(x: x, y: origin.y, width: Self.dotSize, height: Self.dotSize)
            if index < length {
                UIBezierPath(ovalIn: dot).fill()
            } else {
                let outline = UIBezierPath(ovalIn: dot.insetBy(dx: Self.outlineWidth / 2, dy: Self.outlineWidth / 2))
                outline.lineWidth = Self.outlineWidth
                outline.stroke()
            }
        }
    }

    private func update() {
        let progress = String(localized: "\(length) of \(capacity) characters entered", bundle: .module)
        accessibilityLabel = isError ? String(localized: "Incorrect. \(progress)", bundle: .module) : progress
        setNeedsDisplay()
    }

    private func shake() {
        guard window != nil, UIView.areAnimationsEnabled, !UIAccessibility.isReduceMotionEnabled else { return }
        let animation = CAKeyframeAnimation(keyPath: "transform.translation.x")
        animation.values = [0, -8, 8, -6, 6, -3, 3, 0]
        animation.duration = 0.4
        layer.add(animation, forKey: Self.shakeKey)
    }
}
