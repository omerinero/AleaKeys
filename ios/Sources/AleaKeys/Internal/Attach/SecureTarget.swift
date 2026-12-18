/// Keeps the input in wipeable buffers, and wipes the ones that it submitted too.
final class SecureTarget: InputTarget {
    private let lengthRange: ClosedRange<Int>
    private let onSubmit: (AleaSecureBuffer) -> Void
    private var buffer: AleaSecureBuffer
    private var submitted: [AleaSecureBuffer] = []

    init(length: ClosedRange<Int>, onSubmit: @escaping (AleaSecureBuffer) -> Void) {
        precondition(length.lowerBound > 0, "Invalid length range")
        lengthRange = length
        self.onSubmit = onSubmit
        buffer = AleaSecureBuffer(capacity: length.upperBound)
    }

    // Every layout is ASCII, so a character is always one byte.
    var length: Int { buffer.count }

    func deliver(_ bytes: [UInt8]) {
        _ = buffer.append(bytes)
    }

    func deleteLast() {
        _ = buffer.removeLast()
    }

    func submit(dismiss: Bool) -> Bool {
        guard lengthRange.contains(buffer.count) else { return false }
        let result = buffer
        buffer = AleaSecureBuffer(capacity: lengthRange.upperBound)
        submitted.removeAll { $0.count == 0 }
        submitted.append(result)
        onSubmit(result)
        return true
    }

    func wipe() {
        buffer.wipe()
        submitted.forEach { $0.wipe() }
        submitted.removeAll()
    }
}
