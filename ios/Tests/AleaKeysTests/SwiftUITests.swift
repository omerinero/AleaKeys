import SwiftUI
import Testing
import UIKit
@testable import AleaKeys
@testable import AleaKeysSwiftUI

@MainActor
struct SwiftUITests {
    private let keyboard = AleaKeyboard()

    @Test func dismantlingAReplacedFieldKeepsTheNewOneAttached() {
        let (old, new) = (UITextField(), UITextField())
        let coordinator = AleaTextField.Coordinator(keyboard: keyboard, text: .constant(""))
        keyboard.attach(to: old)
        keyboard.attach(to: new)

        AleaTextField.dismantleUIView(old, coordinator: coordinator)
        // Without an input view the field would silently fall back to the system keyboard.
        #expect(new.inputView != nil)

        AleaTextField.dismantleUIView(new, coordinator: coordinator)
        #expect(new.inputView == nil)
    }

    @Test func textEditorsFollowTheSameRules() {
        let (old, new) = (UITextView(), UITextView())
        let coordinator = AleaTextEditor.Coordinator(keyboard: keyboard, text: .constant(""))
        keyboard.attach(to: old)
        keyboard.attach(to: new)

        AleaTextEditor.dismantleUIView(old, coordinator: coordinator)
        #expect(new.inputView != nil)

        let initial = new.inputView
        coordinator.use(AleaKeyboard(), in: new)
        #expect(new.inputView != nil)
        #expect(new.inputView !== initial)
    }

    @Test func changingTheKeyboardOfAFieldAttachesTheNewOne() throws {
        let textField = UITextField()
        let coordinator = AleaTextField.Coordinator(keyboard: keyboard, text: .constant(""))
        keyboard.attach(to: textField)
        let initial = try #require(textField.inputView)

        coordinator.use(keyboard, in: textField)
        #expect(textField.inputView === initial)

        coordinator.use(AleaKeyboard(), in: textField)
        #expect(textField.inputView != nil)
        #expect(textField.inputView !== initial)
    }

    @Test func stoppingAReplacedSecureEntryKeepsTheNewOne() {
        let (old, new) = (UIView(), UIView())
        let coordinator = SecureKeyboardView.Coordinator(keyboard: keyboard, length: 4...6) { _ in }
        coordinator.start(in: old)
        coordinator.start(in: new)

        coordinator.stop(in: old)
        #expect(new.subviews.count == 1)

        coordinator.stop(in: new)
        #expect(new.subviews.isEmpty)
    }

    @Test func changingTheLengthRestartsSecureEntry() throws {
        let container = UIView()
        var submitted: [Int] = []
        let coordinator = SecureKeyboardView.Coordinator(keyboard: keyboard, length: 4...6) { submitted.append($0.count) }
        coordinator.start(in: container)
        try tap("1", in: container)

        coordinator.use(keyboard, length: 2...2, in: container)
        for label in ["1", "2", "Confirm"] { try tap(label, in: container) }

        #expect(submitted == [2])
    }
}
