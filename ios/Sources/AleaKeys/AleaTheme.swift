import UIKit

/// Visual style. Sizes are in points.
public struct AleaTheme: Sendable {
    /// Colors in light mode.
    public var lightColors: AleaColors
    /// Colors in dark mode.
    public var darkColors: AleaColors
    /// Font of the key labels.
    public var font: UIFont
    /// Height of each key.
    public var keyHeight: CGFloat
    /// Space between keys.
    public var keySpacing: CGFloat
    /// Corner radius of the keys.
    public var cornerRadius: CGFloat

    /// Every argument has a default, so only the ones to change need to be given.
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

/// Colors of the keyboard.
public struct AleaColors: Sendable {
    /// Behind the keys.
    public var background: UIColor
    /// The keys.
    public var key: UIColor
    /// The key labels and icons.
    public var label: UIColor

    /// Colors given as `UIColor`, so they can adapt to the trait collection.
    public init(background: UIColor, key: UIColor, label: UIColor) {
        self.background = background
        self.key = key
        self.label = label
    }

    /// The default colors in light mode.
    public static let light = AleaColors(
        background: UIColor(red: 0.82, green: 0.84, blue: 0.86, alpha: 1),
        key: .white,
        label: .black
    )

    /// The default colors in dark mode.
    public static let dark = AleaColors(
        background: UIColor(white: 0.11, alpha: 1),
        key: UIColor(white: 0.26, alpha: 1),
        label: .white
    )
}
