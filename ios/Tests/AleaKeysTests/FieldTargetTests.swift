import Testing
import UIKit
@testable import AleaKeys

@MainActor
struct FieldTargetTests {
    /// Accepts at most two characters, like a host app that limits the length of a field.
    private final class LimitingDelegate: NSObject, UITextFieldDelegate, UITextViewDelegate {
        private(set) var ranges: [NSRange] = []

        func textField(
            _ textField: UITextField,
            shouldChangeCharactersIn range: NSRange,
            replacementString string: String
        ) -> Bool {
            isAllowed(range, string, in: textField.text!)
        }

        func textView(_ textView: UITextView, shouldChangeTextIn range: NSRange, replacementText text: String) -> Bool {
            isAllowed(range, text, in: textView.text)
        }

        private func isAllowed(_ range: NSRange, _ string: String, in text: String) -> Bool {
            ranges.append(range)
            return (text as NSString).replacingCharacters(in: range, with: string).utf16.count <= 2
        }
    }

    @Test func theDelegateCanRejectDigits() {
        let textField = UITextField()
        let delegate = LimitingDelegate()
        textField.delegate = delegate
        let target = FieldTarget(field: textField)

        for digit in ["1", "2", "3"] { target.deliver(Array(digit.utf8)) }

        #expect(textField.text == "12")
        #expect(delegate.ranges == (0...2).map { NSRange(location: $0, length: 0) })
    }

    @Test func theDelegateIsAskedAboutTheDeletedCharacter() {
        let textField = UITextField()
        let delegate = LimitingDelegate()
        textField.insertText("1👍🏽")
        textField.delegate = delegate
        let target = FieldTarget(field: textField)

        target.deleteLast()
        target.deleteLast()
        target.deleteLast()

        #expect(textField.text == "")
        #expect(delegate.ranges == [NSRange(location: 1, length: 4), NSRange(location: 0, length: 1)])
    }

    @Test func textViewsWorkLikeTextFields() {
        let textView = UITextView()
        let delegate = LimitingDelegate()
        textView.delegate = delegate
        let target = FieldTarget(field: textView)

        for character in ["a", "\n", "b"] { target.deliver(Array(character.utf8)) }
        #expect(textView.text == "a\n")
        target.deleteLast()

        #expect(textView.text == "a")
        #expect(target.length == 1)
        #expect(delegate.ranges == [0, 1, 2].map { NSRange(location: $0, length: 0) } + [NSRange(location: 1, length: 1)])
    }

    @Test func attachSetsTheInputViewAndDetachRemovesIt() {
        let textField = UITextField()
        let keyboard = AleaKeyboard()
        keyboard.attach(to: textField)
        #expect(textField.inputView is UIInputView)
        keyboard.detach()
        #expect(textField.inputView == nil)
    }

    @Test func fieldModeWritesIntoTheTextField() throws {
        let textField = UITextField()
        let session = KeyboardSession(config: AleaConfig(), target: FieldTarget(field: textField))
        for key in ["4", "2", "delete"] { session.press(try session.state.rows.key(key)) }
        #expect(textField.text == "4")
    }

    @Test func attachingToATextViewReplacesItsKeyboard() {
        let textView = UITextView()
        let keyboard = AleaKeyboard(config: AleaConfig(profile: .message))
        keyboard.attach(to: textView)
        #expect(textView.inputView is UIInputView)
        keyboard.detach()
        #expect(textView.inputView == nil)
    }
}
