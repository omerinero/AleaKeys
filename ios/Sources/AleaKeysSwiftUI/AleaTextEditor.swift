import AleaKeys
import SwiftUI

/// Field mode: a multiline text view that uses an `AleaKeyboard` instead of the system keyboard.
public struct AleaTextEditor: UIViewRepresentable {
    @Binding private var text: String
    private let keyboard: AleaKeyboard

    /// - Parameters:
    ///   - text: The text, updated as the user types.
    ///   - keyboard: Replaces the system keyboard of the view.
    public init(text: Binding<String>, keyboard: AleaKeyboard) {
        _text = text
        self.keyboard = keyboard
    }

    /// Required by `UIViewRepresentable`. SwiftUI calls it; apps do not.
    public func makeCoordinator() -> Coordinator {
        Coordinator(keyboard: keyboard, text: $text)
    }

    /// Required by `UIViewRepresentable`. SwiftUI calls it; apps do not.
    public func makeUIView(context: Context) -> UITextView {
        let textView = UITextView()
        textView.font = .preferredFont(forTextStyle: .body)
        textView.adjustsFontForContentSizeCategory = true
        textView.backgroundColor = .clear
        textView.delegate = context.coordinator
        keyboard.attach(to: textView)
        return textView
    }

    /// Required by `UIViewRepresentable`. SwiftUI calls it; apps do not.
    public func updateUIView(_ textView: UITextView, context: Context) {
        context.coordinator.text = $text
        context.coordinator.use(keyboard, in: textView)
        if textView.text != text { textView.text = text }
    }

    /// Required by `UIViewRepresentable`. SwiftUI calls it; apps do not.
    public static func dismantleUIView(_ textView: UITextView, coordinator: Coordinator) {
        coordinator.release(textView)
    }

    /// Keeps the text binding and the keyboard in sync. Required by `UIViewRepresentable`.
    @MainActor
    public final class Coordinator: NSObject, UITextViewDelegate {
        private var keyboard: AleaKeyboard
        var text: Binding<String>

        init(keyboard: AleaKeyboard, text: Binding<String>) {
            self.keyboard = keyboard
            self.text = text
        }

        func use(_ newKeyboard: AleaKeyboard, in textView: UITextView) {
            guard newKeyboard !== keyboard else { return }
            release(textView)
            keyboard = newKeyboard
            keyboard.attach(to: textView)
        }

        /// Does nothing if the keyboard already moved to another view: SwiftUI creates the replacement
        /// of a view before it dismantles the old one.
        func release(_ textView: UITextView) {
            if textView.inputView != nil { keyboard.detach() }
        }

        /// Copies the text of the view into the binding.
        public func textViewDidChange(_ textView: UITextView) {
            text.wrappedValue = textView.text
        }
    }
}
