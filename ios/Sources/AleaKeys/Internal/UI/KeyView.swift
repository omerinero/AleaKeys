import UIKit

/// A single key. It looks the same while pressed, so it never reveals the touch.
final class KeyView: UIControl {
    private(set) var key: Key?

    private let theme: AleaTheme
    private let touchGuard: TouchGuard
    private let onPress: (_ key: Key, _ isRepeated: Bool) -> Void
    private let label = UILabel()
    private let icon = UIImageView()
    private var pointer: Int?
    private var repeatTimer: Timer?

    init(theme: AleaTheme, touchGuard: TouchGuard, onPress: @escaping (_ key: Key, _ isRepeated: Bool) -> Void) {
        self.theme = theme
        self.touchGuard = touchGuard
        self.onPress = onPress
        super.init(frame: .zero)
        layer.cornerRadius = theme.cornerRadius
        // Also keeps the fingers on this key from pressing anything else in the window.
        isExclusiveTouch = true
        isAccessibilityElement = true
        accessibilityTraits = .keyboardKey

        label.textColor = theme.color(\.label)
        icon.tintColor = theme.color(\.label)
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

    func show(_ key: Key, shift: ShiftState, numerals: Numerals, isInTopBar: Bool, isContentHidden: Bool) {
        self.key = key
        backgroundColor = isInTopBar ? nil : theme.color(\.key)
        label.text = key.label(shift: shift, numerals: numerals)
        label.font = theme.font.withSize(theme.font.pointSize * key.labelScale)
        label.isHidden = isContentHidden
        icon.preferredSymbolConfiguration = UIImage.SymbolConfiguration(
            font: theme.font.withSize(theme.font.pointSize * (isInTopBar ? 0.75 : 1))
        )
        icon.image = key.symbolName(shift: shift).flatMap { UIImage(systemName: $0) }
        icon.isHidden = isContentHidden && key.canMove
        accessibilityLabel = key.accessibilityLabel(shift: shift, numerals: numerals)
    }

    func touchDown(pointer: Int) -> Bool {
        guard let key, touchGuard.touchDown(pointer: pointer, key: key) else { return false }
        self.pointer = pointer
        return true
    }

    /// Called after every delay of `DeleteRepeat` while the finger is down. Returns whether to go on.
    func touchHeld(isInside: Bool) -> Bool {
        guard let pointer else { return false }
        let currentKey = currentKey(isInside: isInside)
        guard touchGuard.touchHeld(pointer: pointer, key: currentKey), let currentKey else { return false }
        onPress(currentKey, true)
        return true
    }

    func touchUp(isInside: Bool) {
        guard let pointer else { return }
        self.pointer = nil
        stopRepeating()
        let currentKey = currentKey(isInside: isInside)
        if touchGuard.touchUp(pointer: pointer, key: currentKey), let currentKey { onPress(currentKey, false) }
    }

    func touchCancelled() {
        guard let pointer else { return }
        self.pointer = nil
        stopRepeating()
        touchGuard.touchCancelled(pointer: pointer)
    }

    override func didMoveToWindow() {
        super.didMoveToWindow()
        if window == nil { touchCancelled() }
    }

    override func beginTracking(_ touch: UITouch, with event: UIEvent?) -> Bool {
        guard touchDown(pointer: ObjectIdentifier(touch).hashValue) else { return false }
        startRepeating()
        return true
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
        onPress(key, false)
        return true
    }

    /// A key that was removed is no longer where the finger was placed.
    private func currentKey(isInside: Bool) -> Key? {
        isInside && superview != nil ? key : nil
    }

    /// Also runs for keys that do not repeat: `TouchGuard` decides, and stops it the first time.
    private func startRepeating() {
        let timer = Timer(
            fire: Date(timeIntervalSinceNow: Double(DeleteRepeat.delayMilliseconds) / 1000),
            interval: Double(DeleteRepeat.intervalMilliseconds) / 1000,
            repeats: true
        ) { [weak self] timer in
            // Timers of the main run loop fire on the main thread.
            let goesOn = MainActor.assumeIsolated {
                guard let self else { return false }
                return self.touchHeld(isInside: self.isTouchInside)
            }
            if !goesOn { timer.invalidate() }
        }
        RunLoop.main.add(timer, forMode: .common)
        repeatTimer = timer
    }

    private func stopRepeating() {
        repeatTimer?.invalidate()
        repeatTimer = nil
    }
}
