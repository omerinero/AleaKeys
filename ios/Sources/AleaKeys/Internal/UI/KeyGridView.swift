import UIKit

/// Places the keys of the current page. It sets their frames itself because replacing the constraints
/// of every key when the page changes is slow and can make Auto Layout loop.
final class KeyGridView: UIView {
    private let session: KeyboardSession
    private let config: AleaConfig
    private let metrics: KeyboardMetrics
    private let haptics: UIImpactFeedbackGenerator?
    private let touchGuard = TouchGuard()
    private var keyViews: [KeyView] = []
    private var numerals: Numerals

    init(session: KeyboardSession, config: AleaConfig) {
        self.session = session
        self.config = config
        metrics = KeyboardMetrics(theme: config.theme)
        numerals = Numerals(config.numerals, locale: .current)
        haptics = config.haptics == .uniform ? UIImpactFeedbackGenerator(style: .light) : nil
        super.init(frame: .zero)

        let height = heightAnchor.constraint(equalToConstant: metrics.totalHeight(in: session.state))
        height.priority = .required - 1
        height.isActive = true

        updateKeys()
        session.onStateChanged = { [weak self] in self?.updateKeys() }
        registerForTraitChanges([UITraitSceneCaptureState.self]) { (view: KeyGridView, _) in view.updateKeys() }
        registerForTraitChanges([UITraitLayoutDirection.self]) { (view: KeyGridView, _) in view.setNeedsLayout() }
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not supported")
    }

    override func didMoveToWindow() {
        super.didMoveToWindow()
        guard window != nil else { return }
        // The region may have changed in Settings.
        numerals = Numerals(config.numerals, locale: .current)
        updateKeys()
    }

    override func layoutSubviews() {
        super.layoutSubviews()
        let (spacing, state) = (config.theme.keySpacing, session.state)
        let isRightToLeft = effectiveUserInterfaceLayoutDirection == .rightToLeft
        var views = keyViews.makeIterator()
        var y: CGFloat = 0
        for (index, row) in state.rows.enumerated() {
            let height = metrics.rowHeight(at: index, in: state)
            defer { y += height + spacing }
            if index == 0, state.hasTopBar {
                let left = isRightToLeft ? 0 : bounds.width - height
                views.next()?.frame = CGRect(x: left, y: y, width: height, height: height)
                continue
            }
            let widths = row.keys.map { CGFloat(row.width(of: $0)) }
            let total = widths.reduce(0, +)
            let columns = row.hasFixedKeys ? total : CGFloat(state.columns)
            // Includes the gap after the key, so a wide key also takes those between the keys it replaces.
            let columnWidth = (bounds.width + spacing) / columns
            var x = (columns - total) / 2 * columnWidth
            for keyWidth in widths {
                let width = max(0, keyWidth * columnWidth - spacing)
                // Only the fixed keys follow the layout direction.
                let left = row.hasFixedKeys && isRightToLeft ? bounds.width - x - width : x
                views.next()?.frame = CGRect(x: left, y: y, width: width, height: height)
                x += keyWidth * columnWidth
            }
        }
    }

    private func updateKeys() {
        let keys = session.state.rows.flatMap(\.keys)
        while keyViews.count > keys.count { keyViews.removeLast().removeFromSuperview() }
        while keyViews.count < keys.count {
            let view = KeyView(theme: config.theme, touchGuard: touchGuard) { [weak self] key, isRepeated in
                self?.press(key, isRepeated: isRepeated)
            }
            addSubview(view)
            keyViews.append(view)
        }
        let isHidden = config.blockScreenCapture && traitCollection.sceneCaptureState == .active
        for (index, (view, key)) in zip(keyViews, keys).enumerated() {
            view.show(
                key,
                shift: session.state.shift,
                numerals: numerals,
                isInTopBar: index == 0 && session.state.hasTopBar,
                isContentHidden: isHidden
            )
        }
        setNeedsLayout()
    }

    private func press(_ key: Key, isRepeated: Bool) {
        if !isRepeated { haptics?.impactOccurred() }
        session.press(key)
    }
}
