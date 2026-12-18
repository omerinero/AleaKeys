import Testing
@testable import AleaKeys

struct AleaSecureBufferTests {
    @Test func wipeZeroesTheBuffer() {
        let buffer = AleaSecureBuffer(capacity: 4)
        #expect(buffer.append(Array("1234".utf8)))
        #expect(buffer.withBytes { Array($0) } == Array("1234".utf8))

        buffer.wipe()

        #expect(buffer.count == 0)
        #expect(buffer.rawStorage == [0, 0, 0, 0])
    }

    @Test func removingAByteZeroesIt() {
        let buffer = AleaSecureBuffer(capacity: 2)
        #expect(buffer.append([49]))
        #expect(buffer.removeLast())
        #expect(buffer.rawStorage == [0, 0])
        #expect(!buffer.removeLast())
    }
}
