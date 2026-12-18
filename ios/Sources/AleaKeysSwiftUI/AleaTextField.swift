import AleaKeys
import SwiftUI

/// Field mode: a text field that uses an `AleaKeyboard` instead of the system keyboard.
public struct AleaTextField: UIViewRepresentable {
    private let title: String
    @Binding private var text: String
    private let keyboard: AleaKeyboard
    private let isSecure: Bool

    /// - Parameter isSecure: Hides the entered characters.
    public init(_ title: String, text: Binding<String>, keyboard: AleaKeyboard, isSecure: Bool = false) {
        self.title = title
        _text = text
        self.keyboard = keyboard
        self.isSecure = isSecure
    }

    public func makeCoordinator() -> Coordinator {
        Coordinator(keyboard: keyboard, text: $text)
    }

    public func makeUIView(context: Context) -> UITextField {
        let textField = UITextField()
        textField.setContentHuggingPriority(.required, for: .vertical)
        textField.addTarget(context.coordinator, action: #selector(Coordinator.textChanged), for: .editingChanged)
        keyboard.attach(to: textField)
        return textField
    }

    public func updateUIView(_ textField: UITextField, context: Context) {
        context.coordinator.text = $text
        context.coordinator.use(keyboard, in: textField)
        textField.placeholder = title
        textField.isSecureTextEntry = isSecure
        if textField.text != text { textField.text = text }
    }

    public static func dismantleUIView(_ textField: UITextField, coordinator: Coordinator) {
        coordinator.release(textField)
    }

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
