/// Decides which touches press a key. While a finger is on a key, the others are ignored, and a touch
/// presses nothing if its key moved. Otherwise a reshuffle could make a finger press a different key
/// than the one it was placed on.
final class TouchGuard {
    private var active: (pointer: Int, key: Key, hasRepeated: Bool)?

    /// A finger was placed on `key`. Returns whether it is followed. If not, it must be ignored.
    func touchDown(pointer: Int, key: Key) -> Bool {
        guard active == nil else { return false }
        active = (pointer, key, false)
        return true
    }

    /// A finger is still down after the delay or the interval of `DeleteRepeat`. `key` is the one that is
    /// now under it, or `nil` if it moved away. Returns whether the key is pressed again. If not, it no
    /// longer repeats.
    func touchHeld(pointer: Int, key: Key?) -> Bool {
        guard let active, active.pointer == pointer, key == active.key, active.key.role == .delete else { return false }
        self.active?.hasRepeated = true
        return true
    }

    /// A finger was lifted from `key`, the one that is now where it was placed, or `nil` if it was
    /// lifted somewhere else. Returns whether the key is pressed. A key that repeated is not.
    func touchUp(pointer: Int, key: Key?) -> Bool {
        guard let active, active.pointer == pointer else { return false }
        self.active = nil
        return key == active.key && !active.hasRepeated
    }

    func touchCancelled(pointer: Int) {
        if active?.pointer == pointer { active = nil }
    }
}
