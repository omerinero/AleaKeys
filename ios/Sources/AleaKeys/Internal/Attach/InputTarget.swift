/// Destination of the input.
@MainActor
protocol InputTarget: AnyObject {
    var length: Int { get }
    func deliver(_ bytes: [UInt8])
    func deleteLast()
    /// Returns whether the input was accepted. With `dismiss`, the input also ends.
    func submit(dismiss: Bool) -> Bool
    /// Erases what this target holds.
    func wipe()
}
