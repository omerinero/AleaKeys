import UIKit

public struct AleaTheme: Sendable {
    public var lightColors: AleaColors
    public var darkColors: AleaColors
    public var font: UIFont
    public var keyHeight: CGFloat
    public var keySpacing: CGFloat
    public var cornerRadius: CGFloat

    public init(
        lightColors: AleaColors = .light,
        darkColors: AleaColors = .dark,
        font: UIFont = .systemFont(ofSize: 26),
        keyHeight: CGFloat = 52,
        keySpacing: CGFloat = 6,
        cornerRadius: CGFloat = 8
    ) {
        self.lightColors = lightColors
        self.darkColors = darkColors
        self.font = font
        self.keyHeight = keyHeight
        self.keySpacing = keySpacing
        self.cornerRadius = cornerRadius
    }
}

public struct AleaColors: Sendable {
    public var background: UIColor
    public var key: UIColor
    public var label: UIColor

    public init(background: UIColor, key: UIColor, label: UIColor) {
        self.background = background
        self.key = key
        self.label = label
    }

    public static let light = AleaColors(
        background: UIColor(red: 0.82, green: 0.84, blue: 0.86, alpha: 1),
        key: .white,
        label: .black
    )

    public static let dark = AleaColors(
        background: UIColor(white: 0.11, alpha: 1),
        key: UIColor(white: 0.26, alpha: 1),
        label: .white
    )
}
