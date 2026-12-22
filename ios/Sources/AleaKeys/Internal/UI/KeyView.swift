import UIKit

/// A single key. It looks the same while pressed, so it never reveals the touch.
final class KeyView: UIControl {
    private(set) var key: Key?

    private let theme: AleaTheme
    private let touchGuard: TouchGuard
    private let onPress: (Key) -> Void
    private let label = UILabel()
    private let icon = UIImageView()
    private var pointer: Int?

    init(theme: AleaTheme, touchGuard: TouchGuard, onPress: @escaping (Key) -> Void) {
        self.theme = theme
        self.touchGuard = touchGuard
        self.onPress = onPress
        super.init(frame: .zero)
        backgroundColor = theme.color(\.key)
        layer.cornerRadius = theme.cornerRadius
        // Also keeps the fingers on this key from pressing anything else in the window.
        isExclusiveTouch = true
        isAccessibilityElement = true
        accessibilityTraits = .keyboardKey

        label.textColor = theme.color(\.label)
        icon.tintColor = theme.color(\.label)
        icon.preferredSymbolConfiguration = UIImage.SymbolConfiguration(font: theme.font)
        for view in [label, icon] {
            view.translatesAutoresizingMaskIntoConstraints = false
            addSubview(view)
            NSLayoutConstraint.activate([
                view.centerXAnchor.constraint(equalTo: centerXAnchor),
                view.centerYAnchor.constraint(equalTo: centerYAnchor),
            ])
        }
        // The space icon is wider than the other ones, and does not fit in a narrow key at full size.
        icon.contentMode = .scaleAspectFit
        icon.widthAnchor.constraint(lessThanOrEqualTo: widthAnchor, multiplier: 0.75).isActive = true
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not supported")
    }

    func show(_ key: Key, shift: ShiftState, isContentHidden: Bool) {
        self.key = key
        label.text = key.label(shift: shift)
        label.font = theme.font.withSize(theme.font.pointSize * key.labelScale)
        label.isHidden = isContentHidden
        icon.image = key.symbolName(shift: shift).flatMap { UIImage(systemName: $0) }
        icon.isHidden = isContentHidden && key.canMove
        accessibilityLabel = key.accessibilityLabel(shift: shift)
    }

    func touchDown(pointer: Int) -> Bool {
        guard let key, touchGuard.touchDown(pointer: pointer, key: key) else { return false }
        self.pointer = pointer
        return true
    }

    func touchUp(isInside: Bool) {
        guard let pointer else { return }
        self.pointer = nil
        // A key that was removed is no longer where the finger was placed.
        let currentKey = isInside && superview != nil ? key : nil
        if touchGuard.touchUp(pointer: pointer, key: currentKey), let currentKey { onPress(currentKey) }
    }

    func touchCancelled() {
        guard let pointer else { return }
        self.pointer = nil
        touchGuard.touchCancelled(pointer: pointer)
    }

    override func beginTracking(_ touch: UITouch, with event: UIEvent?) -> Bool {
        touchDown(pointer: ObjectIdentifier(touch).hashValue)
    }

    override func endTracking(_ touch: UITouch?, with event: UIEvent?) {
        super.endTracking(touch, with: event)
        touchUp(isInside: isTouchInside)
    }

    override func cancelTracking(with event: UIEvent?) {
        super.cancelTracking(with: event)
        touchCancelled()
    }

    /// Screen readers press the key without touching it.
    override func accessibilityActivate() -> Bool {
        guard let key else { return false }
        onPress(key)
        return true
    }
}
