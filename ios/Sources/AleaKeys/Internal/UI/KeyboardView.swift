import UIKit

final class KeyboardView: UIInputView {
    var onShow: (() -> Void)?

    private let session: KeyboardSession

    init(session: KeyboardSession, config: AleaConfig) {
        self.session = session
        super.init(frame: .zero, inputViewStyle: .default)

        allowsSelfSizing = true
        // Required for self-sizing: otherwise UIKit pins the input view to its initial zero height.
        translatesAutoresizingMaskIntoConstraints = false
        backgroundColor = config.theme.color(\.background)

        let spacing = config.theme.keySpacing
        let grid = KeyGridView(session: session, config: config)
        grid.translatesAutoresizingMaskIntoConstraints = false
        addSubview(grid)
        // Lets the temporary zero-size frame used during presentation win over the bottom margin.
        let bottom = grid.bottomAnchor.constraint(equalTo: safeAreaLayoutGuide.bottomAnchor, constant: -spacing)
        bottom.priority = .required - 1
        let trailing = grid.trailingAnchor.constraint(equalTo: safeAreaLayoutGuide.trailingAnchor, constant: -spacing)
        trailing.priority = .required - 1
        NSLayoutConstraint.activate([
            grid.topAnchor.constraint(equalTo: topAnchor, constant: spacing),
            grid.leadingAnchor.constraint(equalTo: safeAreaLayoutGuide.leadingAnchor, constant: spacing),
            trailing,
            bottom,
        ])
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not supported")
    }

    override func didMoveToWindow() {
        super.didMoveToWindow()
        if window == nil { session.wipe() } else { onShow?() }
    }
}
