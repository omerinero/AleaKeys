import UIKit

/// What `UITextField` and `UITextView` have in common.
@MainActor
protocol FieldInput: UIView, UITextInput {
    static var didBeginEditing: Notification.Name { get }
    var inputView: UIView? { get set }
    var content: String { get }
    /// Asks the delegate, as the system keyboard does. UIKit does not do it for programmatic changes,
    /// so limits set by the app, such as a maximum length, would be ignored.
    func allowsReplacing(_ range: NSRange, with text: String) -> Bool
}

extension UITextField: FieldInput {
    static var didBeginEditing: Notification.Name { textDidBeginEditingNotification }
    var content: String { text ?? "" }

    func allowsReplacing(_ range: NSRange, with text: String) -> Bool {
        delegate?.textField?(self, shouldChangeCharactersInRanges: [NSValue(range: range)], replacementString: text)
            ?? delegate?.textField?(self, shouldChangeCharactersIn: range, replacementString: text)
            ?? true
    }
}

extension UITextView: FieldInput {
    static var didBeginEditing: Notification.Name { textDidBeginEditingNotification }
    var content: String { text ?? "" }

    func allowsReplacing(_ range: NSRange, with text: String) -> Bool {
        delegate?.textView?(self, shouldChangeTextInRanges: [NSValue(range: range)], replacementText: text)
            ?? delegate?.textView?(self, shouldChangeTextIn: range, replacementText: text)
            ?? true
    }
}
