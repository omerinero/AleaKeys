/// Behavior of the keyboard: every event produces a new state and the effects to run.
///
/// It must match the other platform. `test-resources/` verifies it.
struct KeyboardStateMachine {
    private(set) var state: KeyboardState

    private let config: AleaConfig
    private let shuffler: Shuffler
    private let arranger: KeyArranger
    private let firstPage: PageId
    /// Rows of every page in their unshuffled positions.
    private let pages: [PageId: [KeyRow]]

    init(config: AleaConfig, layout: Layout, shuffler: Shuffler) {
        self.config = config
        self.shuffler = shuffler
        let arranger = KeyArranger(config: config)
        self.arranger = arranger
        firstPage = layout.pages[0].id
        pages = Dictionary(uniqueKeysWithValues: layout.pages.map { ($0.id, arranger.arrange($0)) })
        state = KeyboardState(
            page: firstPage,
            shift: .off,
            rows: [],
            maximumRowCount: pages.values.map(\.count).max() ?? 0,
            hasTopBar: arranger.hasTopBar
        )
        state.rows = placeKeys(of: firstPage)
    }

    mutating func handle(_ event: KeyboardEvent) -> [KeyboardEffect] {
        var effects: [KeyboardEffect] = []
        var page = state.page
        var shift = state.shift
        var movesKeys = config.shuffle == .onEachKeystroke
        switch event {
        case .show:
            page = firstPage
            shift = .off
            movesKeys = true
        case .keyPressed(let key):
            effects.append(.deliverBytes(shift == .off ? key.value : key.shiftedValue))
            if key.role == .character {
                if shift == .once { shift = .off }
            } else {
                movesKeys = movesKeys || config.shuffle == .onEachWord
            }
        case .shift:
            // A second tap locks. It does not depend on time because the key may move in between.
            shift = switch shift {
            case .off: .once
            case .once: .locked
            case .locked: .off
            }
        case .pageSwitch(let newPage):
            page = newPage
            movesKeys = true
        case .delete:
            effects.append(.deleteLast)
        case .confirm:
            switch config.actionKey {
            case .confirm: effects.append(.submit)
            case .send: effects.append(.send)
            }
        case .inputAccepted:
            // `onEachKeystroke` already moved them when the key was pressed.
            movesKeys = config.shuffle != .onEachKeystroke
        case .reshuffleRequested:
            movesKeys = true
        }
        if movesKeys { state.rows = placeKeys(of: page) }
        if movesKeys, config.shuffle != .never { effects.append(.reshuffle) }
        state.page = page
        state.shift = shift
        return effects
    }

    private func placeKeys(of page: PageId) -> [KeyRow] {
        let rows = pages[page]!
        return config.shuffle == .never ? rows : arranger.shuffle(rows, with: shuffler)
    }
}
