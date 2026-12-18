enum PageId: String {
    case letters, digits, symbols
}

struct Page {
    let id: PageId
    /// Maximum number of keys in a row of characters.
    let columns: Int
    let rows: [[Key]]
}
