/// What has to be done after an event, in order.
enum KeyboardEffect: Equatable {
    /// Write these bytes. They are constants of the layout, not a copy of the input.
    case deliverBytes([UInt8])
    case deleteLast
    /// Report that the keys moved. The new positions are already in the state.
    case reshuffle
    /// Finish the input.
    case submit
    /// Send the input and wait for another one.
    case send
}
