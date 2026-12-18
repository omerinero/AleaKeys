import UIKit

/// Writes into a text field.
final class FieldTarget: InputTarget {
    private weak var field: (any FieldInput)?

    init(field: some FieldInput) {
        self.field = field
    }

    var length: Int {
        guard let field else { return 0 }
        return field.offset(from: field.beginningOfDocument, to: field.endOfDocument)
    }

    func deliver(_ bytes: [UInt8]) {
        guard let field else { return }
        let text = String(decoding: bytes, as: UTF8.self)
        if field.allowsReplacing(selection(in: field), with: text) { field.insertText(text) }
    }

    func deleteLast() {
        guard let field else { return }
        var range = selection(in: field)
        if range.length == 0 {
            guard range.location > 0 else { return }
            range = (field.content as NSString).rangeOfComposedCharacterSequence(at: range.location - 1)
        }
        if field.allowsReplacing(range, with: "") { field.deleteBackward() }
    }

    func submit(dismiss: Bool) -> Bool {
        if dismiss { field?.resignFirstResponder() }
        return true
    }

    func wipe() {}

    private func selection(in field: any FieldInput) -> NSRange {
        // There is no selection while the field is not being edited. Text is then added at the end.
        guard let selected = field.selectedTextRange else { return NSRange(location: length, length: 0) }
        return NSRange(
            location: field.offset(from: field.beginningOfDocument, to: selected.start),
            length: field.offset(from: selected.start, to: selected.end)
        )
    }
}
