import Darwin

/// Wipeable storage for the entered characters, as ASCII bytes.
///
/// Memory is allocated once at full capacity, so growing never leaves copies behind.
/// It is zeroed by `wipe()`, when the keyboard that created it is destroyed, and on deallocation.
public final class AleaSecureBuffer {
    private let storage: UnsafeMutableRawBufferPointer
    /// The number of characters entered.
    public private(set) var count = 0

    init(capacity: Int) {
        storage = .allocate(byteCount: capacity, alignment: 1)
        zero()
    }

    deinit {
        zero()
        storage.deallocate()
    }

    /// Gives temporary access to the bytes. Do not let the pointer escape the closure.
    public func withBytes<Result>(_ body: (UnsafeRawBufferPointer) throws -> Result) rethrows -> Result {
        try body(UnsafeRawBufferPointer(rebasing: storage[..<count]))
    }

    /// Overwrites the whole buffer with zeros.
    public func wipe() {
        zero()
        count = 0
    }

    /// Returns whether `bytes` fit. If not, nothing is added.
    func append(_ bytes: [UInt8]) -> Bool {
        guard count + bytes.count <= storage.count else { return false }
        for byte in bytes {
            storage[count] = byte
            count += 1
        }
        return true
    }

    /// Returns whether there was a byte to remove.
    func removeLast() -> Bool {
        guard count > 0 else { return false }
        count -= 1
        storage[count] = 0
        return true
    }

    /// Full backing storage, for verifying that it was zeroed.
    var rawStorage: [UInt8] { Array(storage) }

    private func zero() {
        // Unlike memset, memset_s is never optimized away.
        _ = memset_s(storage.baseAddress, storage.count, 0, storage.count)
    }
}
