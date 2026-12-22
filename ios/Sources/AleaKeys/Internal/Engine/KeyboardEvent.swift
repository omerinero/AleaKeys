/// What can happen to the keyboard.
enum KeyboardEvent: Equatable {
    case show
    /// A key that writes something was pressed.
    case keyPressed(Key)
    case shift
    case pageSwitch(PageId)
    case delete
    /// The key that finishes the input was pressed, whichever it is.
    case confirm
    /// The destination of the input accepted it.
    case inputAccepted
    case reshuffleRequested

    /// The event of pressing `key`.
    static func press(_ key: Key) -> KeyboardEvent {
        switch key.role {
        case .character, .space, .newline: .keyPressed(key)
        case .shift: .shift
        case .pageSwitch: .pageSwitch(key.page!)
        case .delete: .delete
        case .confirm, .send: .confirm
        case .reshuffle: .reshuffleRequested
        }
    }
}
