import AleaKeys
import SwiftUI

/// Field mode: a text field that uses an `AleaKeyboard` instead of the system keyboard.
public struct AleaTextField: UIViewRepresentable {
    private let title: String
    @Binding private var text: String
    private let keyboard: AleaKeyboard
    private let isSecure: Bool

    /// - Parameters:
    ///   - title: The placeholder shown while the field is empty.
    ///   - text: The text, updated as the user types.
    ///   - keyboard: Replaces the system keyboard of the field.
    ///   - isSecure: Hides the entered characters.
    public init(_ title: String, text: Binding<String>, keyboard: AleaKeyboard, isSecure: Bool = false) {
        self.title = title
        _text = text
        self.keyboard = keyboard
        self.isSecure = isSecure
    }

    /// Required by `UIViewRepresentable`. SwiftUI calls it; apps do not.
    public func makeCoordinator() -> Coordinator {
        Coordinator(keyboard: keyboard, text: $text)
    }

    /// Required by `UIViewRepresentable`. SwiftUI calls it; apps do not.
    public func makeUIView(context: Context) -> UITextField {
        let textField = UITextField()
        textField.setContentHuggingPriority(.required, for: .vertical)
        textField.addTarget(context.coordinator, action: #selector(Coordinator.textChanged), for: .editingChanged)
        keyboard.attach(to: textField)
        return textField
    }

    /// Required by `UIViewRepresentable`. SwiftUI calls it; apps do not.
    public func updateUIView(_ textField: UITextField, context: Context) {
        context.coordinator.text = $text
        context.coordinator.use(keyboard, in: textField)
        textField.placeholder = title
        textField.isSecureTextEntry = isSecure
        if textField.text != text { textField.text = text }
    }

    /// Required by `UIViewRepresentable`. SwiftUI calls it; apps do not.
    public static func dismantleUIView(_ textField: UITextField, coordinator: Coordinator) {
        coordinator.release(textField)
    }

    /// Keeps the text binding and the keyboard in sync. Required by `UIViewRepresentable`.
    @MainActor
    public final class Coordinator {
        private var keyboard: AleaKeyboard
        var text: Binding<String>

        init(keyboard: AleaKeyboard, text: Binding<String>) {
            self.keyboard = keyboard
            self.text = text
        }

        func use(_ newKeyboard: AleaKeyboard, in textField: UITextField) {
            guard newKeyboard !== keyboard else { return }
            release(textField)
            keyboard = newKeyboard
            keyboard.attach(to: textField)
        }

        /// Does nothing if the keyboard already moved to another field: SwiftUI creates the replacement
        /// of a view before it dismantles the old one.
        func release(_ textField: UITextField) {
            if textField.inputView != nil { keyboard.detach() }
        }

        @objc func textChanged(_ textField: UITextField) {
            text.wrappedValue = textField.text ?? ""
        }
    }
}
