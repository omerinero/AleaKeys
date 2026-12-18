/// Fisher–Yates shuffle, exactly as defined in ADR 0003.
struct Shuffler {
    private static let byteValues = 256

    private let source: any RandomSource

    init(source: any RandomSource) {
        self.source = source
    }

    func shuffle<Item>(_ items: [Item]) -> [Item] {
        var result = items
        for index in stride(from: result.count - 1, to: 0, by: -1) {
            result.swapAt(index, nextIndex(bound: index + 1))
        }
        return result
    }

    /// An unbiased index below `bound`: the bytes that would favor the lowest indices are discarded.
    private func nextIndex(bound: Int) -> Int {
        precondition((1...Self.byteValues).contains(bound), "A byte cannot choose among \(bound) items")
        let limit = Self.byteValues - Self.byteValues % bound
        while true {
            let byte = Int(source.nextByte())
            if byte < limit { return byte % bound }
        }
    }
}
