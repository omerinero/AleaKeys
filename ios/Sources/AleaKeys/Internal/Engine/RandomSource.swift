/// Where the shuffle takes its random bytes from. Only the tests use one that is not the system's.
protocol RandomSource: AnyObject {
    func nextByte() -> UInt8
}

/// The CSPRNG of the system.
final class SystemRandomSource: RandomSource {
    private var generator = SystemRandomNumberGenerator()

    func nextByte() -> UInt8 {
        generator.next()
    }
}
