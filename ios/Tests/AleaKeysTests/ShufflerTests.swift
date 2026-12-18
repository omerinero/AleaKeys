import Testing
@testable import AleaKeys

struct ShufflerTests {
    @Test func systemBytesAreUniform() {
        let source = SystemRandomSource()
        var counts = Array(repeating: 0, count: 256)
        for _ in 0..<1_000_000 { counts[Int(source.nextByte())] += 1 }
        // 12% of the expected count is more than 7 standard deviations.
        let expected = 1_000_000 / 256.0
        #expect(counts.allSatisfy { abs(Double($0) - expected) < expected * 0.12 })
    }

    @Test func shuffleIsUniform() {
        let runs = 100_000
        let shuffler = Shuffler(source: SystemRandomSource())
        var counts = Array(repeating: Array(repeating: 0, count: 10), count: 10)
        for _ in 0..<runs {
            for (position, digit) in shuffler.shuffle(Array(0...9)).enumerated() { counts[digit][position] += 1 }
        }
        // 7% of the expected count is more than 7 standard deviations.
        let expected = Double(runs) / 10
        #expect(counts.joined().allSatisfy { abs(Double($0) - expected) < expected * 0.07 })
    }

    @Test func keepsEveryItem() {
        #expect(Shuffler(source: SystemRandomSource()).shuffle(Array(0..<100)).sorted() == Array(0..<100))
    }
}
