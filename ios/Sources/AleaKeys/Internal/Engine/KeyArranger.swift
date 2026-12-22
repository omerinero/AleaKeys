/// Decides which keys are visible and where they can be, as defined in ADR 0003.
struct KeyArranger {
    private let config: AleaConfig

    init(config: AleaConfig) {
        self.config = config
    }

    /// Whether the reshuffle key is in a bar above the others.
    var hasTopBar: Bool {
        config.reshuffleKeyPosition == .top && showsReshuffleKey
    }

    /// The visible keys of `page` in their unshuffled positions.
    func arrange(_ page: Page) -> [KeyRow] {
        var visibleRows = page.rows.map { $0.filter(isVisible) }
        var topBar: [KeyRow] = []
        if hasTopBar {
            topBar = [KeyRow(keys: visibleRows.joined().filter { $0.role == .reshuffle }, hasFixedKeys: true)]
            visibleRows = visibleRows.map { row in row.filter { $0.role != .reshuffle } }
        }
        let floating = visibleRows.joined().filter(isFloating)
        let remainingRows = visibleRows
            .map { row in row.filter { !isFloating($0) } }
            .filter { !$0.isEmpty }
        let characterRows = remainingRows.filter { $0.allSatisfy(isShuffled) }
        let fixedRows = remainingRows.filter { !$0.allSatisfy(isShuffled) }
        return topBar
            + addFloatingKeys(floating, to: characterRows, columns: page.columns)
            .map { KeyRow(keys: $0, hasFixedKeys: false) }
            + fixedRows.map { KeyRow(keys: $0, hasFixedKeys: true) }
    }

    /// Moves every key that is not fixed to a random position.
    func shuffle(_ rows: [KeyRow], with shuffler: Shuffler) -> [KeyRow] {
        var shuffled = shuffler.shuffle(rows.flatMap(\.keys).filter(isShuffled)).makeIterator()
        return rows.map { row in
            KeyRow(keys: row.keys.map { isShuffled($0) ? shuffled.next()! : $0 }, hasFixedKeys: row.hasFixedKeys)
        }
    }

    private func addFloatingKeys(_ floating: [Key], to rows: [[Key]], columns: Int) -> [[Key]] {
        guard !floating.isEmpty else { return rows }
        let keys = rows.joined() + floating
        var sizes = rows.map(\.count)
        if keys.count <= sizes.count * columns {
            // Fill the gaps, starting from the last row.
            var remaining = floating.count
            for index in sizes.indices.reversed() {
                let added = min(remaining, columns - sizes[index])
                sizes[index] += added
                remaining -= added
            }
        } else {
            let count = (keys.count + columns - 1) / columns
            sizes = (0..<count).map { keys.count / count + ($0 < keys.count % count ? 1 : 0) }
        }
        var next = keys.makeIterator()
        return sizes.map { size in (0..<size).map { _ in next.next()! } }
    }

    private var showsReshuffleKey: Bool {
        config.showReshuffleKey && config.shuffle != .never
    }

    private func isVisible(_ key: Key) -> Bool {
        switch key.role {
        case .space: config.showSpaceKey
        case .newline: config.showNewlineKey
        case .reshuffle: showsReshuffleKey
        case .confirm: config.actionKey == .confirm
        case .send: config.actionKey == .send
        case .character, .shift, .pageSwitch, .delete: true
        }
    }

    /// Whether the key leaves its fixed position to be shuffled among the characters.
    private func isFloating(_ key: Key) -> Bool {
        guard config.shuffle != .never else { return false }
        return switch key.role {
        case .shift, .pageSwitch: config.shuffleModifierKeys
        case .space: config.shuffleSpace
        default: false
        }
    }

    private func isShuffled(_ key: Key) -> Bool {
        key.isShufflable || isFloating(key)
    }
}
