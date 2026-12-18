import UIKit

/// In-app keyboard whose keys are placed in random positions.
///
/// Keep a strong reference to it while in use: the input is wiped when it is deallocated.
/// An instance drives one input at a time; starting a new one detaches the previous one.
@MainActor
public final class AleaKeyboard {
    /// The configuration given on creation.
    public let config: AleaConfig
    /// Called on the main thread for every `AleaEvent`. Events never contain the entered characters.
    public var onEvent: ((AleaEvent) -> Void)?

    private var session: KeyboardSession?
    private var view: KeyboardView?
    private weak var field: (any FieldInput)?

    /// Nothing is shown until `attach(to:)` or `startSecureEntry(in:length:onSubmit:)` is called.
    public init(config: AleaConfig = AleaConfig()) {
        self.config = config
    }

    isolated deinit {
        detach()
    }

    /// Field mode: the keyboard replaces the system keyboard of `textField` and writes into it.
    public func attach(to textField: UITextField) {
        attach(toField: textField)
    }

    /// Field mode for multiline text: the keyboard replaces the system keyboard of `textView` and writes
    /// into it.
    public func attach(to textView: UITextView) {
        attach(toField: textView)
    }

    /// Secure mode: shows the keyboard inside `container` and delivers the input as wipeable bytes.
    ///
    /// - Parameters:
    ///   - container: The view that shows the keyboard. The keyboard fills it, edge to edge.
    ///   - length: Accepted input length. Confirming a shorter input does nothing. `nil` uses the
    ///     default of the profile.
    ///   - onSubmit: Receives the input. Call `wipe()` on it as soon as it has been used. It is also
    ///     wiped when this keyboard is detached, deallocated, or leaves the window.
    public func startSecureEntry(
        in container: UIView,
        length: ClosedRange<Int>? = nil,
        onSubmit: @escaping (AleaSecureBuffer) -> Void
    ) {
        let session = start(target: SecureTarget(length: length ?? config.profile.defaultLength, onSubmit: onSubmit))
        let view = makeView(session: session)
        view.onShow = { [weak session] in session?.show() }
        container.addSubview(view)
        NSLayoutConstraint.activate([
            view.topAnchor.constraint(equalTo: container.topAnchor),
            view.bottomAnchor.constraint(equalTo: container.bottomAnchor),
            view.leadingAnchor.constraint(equalTo: container.leadingAnchor),
            view.trailingAnchor.constraint(equalTo: container.trailingAnchor),
        ])
    }

    /// Moves the keys to new random positions.
    public func reshuffle() {
        session?.reshuffle()
    }

    /// Removes the keyboard and wipes every buffer it created.
    public func detach() {
        // Cleared first because wiping the input sends an event, whose handler may use this keyboard.
        let (session, view, field) = (session, view, field)
        self.session = nil
        self.view = nil
        self.field = nil
        if let field {
            NotificationCenter.default.removeObserver(self)
            field.inputView = nil
            if field.isFirstResponder { field.reloadInputViews() }
        }
        session?.wipe()
        view?.removeFromSuperview()
    }

    private func attach<Field: FieldInput>(toField field: Field) {
        let session = start(target: FieldTarget(field: field))
        field.inputView = makeView(session: session)
        NotificationCenter.default.addObserver(
            self,
            selector: #selector(fieldDidBeginEditing),
            name: Field.didBeginEditing,
            object: field
        )
        self.field = field
        if field.isFirstResponder {
            field.reloadInputViews()
            session.show()
        }
    }

    @objc private func fieldDidBeginEditing() {
        session?.show()
    }

    private func start(target: any InputTarget) -> KeyboardSession {
        detach()
        let session = KeyboardSession(config: config, target: target)
        session.onEvent = { [weak self] in self?.onEvent?($0) }
        self.session = session
        return session
    }

    private func makeView(session: KeyboardSession) -> KeyboardView {
        let view = KeyboardView(session: session, config: config)
        self.view = view
        return view
    }
}
