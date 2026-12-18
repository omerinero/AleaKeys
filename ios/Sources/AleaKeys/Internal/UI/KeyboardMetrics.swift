import UIKit

/// Sizes in points.
struct KeyboardMetrics {
    let theme: AleaTheme

    /// Height of the keys of `row`. Every page is as tall as the tallest one, so that the fixed keys do
    /// not move when the page changes.
    func keyHeight(of row: KeyRow, in state: KeyboardState) -> CGFloat {
        guard !row.hasFixedKeys else { return theme.keyHeight }
        let fixedRows = state.rows.count(where: \.hasFixedKeys)
        let available = (theme.keyHeight + theme.keySpacing) * CGFloat(state.maximumRowCount - fixedRows)
        return available / CGFloat(state.rows.count - fixedRows) - theme.keySpacing
    }
}
