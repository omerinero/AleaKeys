import UIKit

/// Sizes in points.
struct KeyboardMetrics {
    /// Height of the bar above the keys, and minimum width of its key.
    static let topBarHeight: CGFloat = 44

    let theme: AleaTheme

    /// Height of the row at `index`. Every page is as tall as the tallest one, so that the fixed keys do
    /// not move when the page changes.
    func rowHeight(at index: Int, in state: KeyboardState) -> CGFloat {
        if index == 0, state.hasTopBar { return Self.topBarHeight }
        guard !state.rows[index].hasFixedKeys else { return theme.keyHeight }
        let fixedRows = state.rows.count(where: \.hasFixedKeys)
        let available = (theme.keyHeight + theme.keySpacing) * CGFloat(state.maximumRowCount - fixedRows)
        return available / CGFloat(state.rows.count - fixedRows) - theme.keySpacing
    }

    /// Height of all rows, the same for every page.
    func totalHeight(in state: KeyboardState) -> CGFloat {
        state.rows.indices.map { rowHeight(at: $0, in: state) + theme.keySpacing }.reduce(-theme.keySpacing, +)
    }
}
