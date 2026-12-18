/// A row of keys, in display order.
struct KeyRow: Equatable {
    let keys: [Key]
    /// Rows with fixed keys fill the whole width and follow the layout direction. The others are
    /// centered, have keys of the same size and always go from left to right.
    let hasFixedKeys: Bool

    /// Relative width of a key of this row.
    func width(of key: Key) -> Int {
        hasFixedKeys ? key.width : 1
    }
}
