/// Everything that the UI needs to draw the keyboard.
struct KeyboardState: Equatable {
    var page: PageId
    var shift: ShiftState
    /// Rows of the visible page.
    var rows: [KeyRow]
    /// Number of rows of the tallest page.
    let maximumRowCount: Int
    /// Whether the first row is the bar above the keys, with the reshuffle key only.
    let hasTopBar: Bool

    /// Number of keys in the longest row of characters.
    var columns: Int {
        rows.filter { !$0.hasFixedKeys }.map(\.keys.count).max() ?? 1
    }
}

enum ShiftState: String {
    case off
    /// Applies to the next character only.
    case once
    case locked
}
