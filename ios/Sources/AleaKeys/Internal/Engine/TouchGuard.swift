/// Decides which touches press a key. While a finger is on a key, the others are ignored, and a touch
/// presses nothing if its key moved. Otherwise a reshuffle could make a finger press a different key
/// than the one it was placed on.
final class TouchGuard {
    private var active: (pointer: Int, key: Key)?

    /// A finger was placed on `key`. Returns whether it is followed. If not, it must be ignored.
    func touchDown(pointer: Int, key: Key) -> Bool {
        guard active == nil else { return false }
        active = (pointer, key)
        return true
    }

    /// A finger was lifted from `key`, the one that is now where it was placed, or `nil` if it was
    /// lifted somewhere else. Returns whether the key is pressed.
    func touchUp(pointer: Int, key: Key?) -> Bool {
        guard let active, active.pointer == pointer else { return false }
        self.active = nil
        return key == active.key
    }

    func touchCancelled(pointer: Int) {
        if active?.pointer == pointer { active = nil }
    }
}
