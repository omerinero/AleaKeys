/// A key as declared in `layouts/`.
struct Key: Hashable {
    let role: KeyRole
    /// UTF-8 bytes that the key writes. Empty if it writes nothing.
    let value: [UInt8]
    /// Bytes written while shift is on.
    let shiftedValue: [UInt8]
    /// Text drawn on the key. Empty if the platform draws an icon.
    let display: String
    let shiftedDisplay: String
    /// Page opened by a page key.
    let page: PageId?
    /// Relative width in a row with fixed keys.
    let width: Int
    /// Whether every configuration shuffles the key.
    let isShufflable: Bool
}
