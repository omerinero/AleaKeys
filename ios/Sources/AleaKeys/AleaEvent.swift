/// Keyboard events. They never reveal which key was pressed.
public enum AleaEvent: Equatable, Sendable {
    /// The input now contains `length` characters. It is 0 after the input is submitted or wiped.
    case inputChanged(length: Int)
    /// The keys moved to new positions.
    case reshuffled
    /// The confirm key was pressed and the input was accepted.
    case confirmed
    /// The send key was pressed and the input was accepted.
    case sendRequested
}
