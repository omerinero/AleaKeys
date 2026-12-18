import Testing
import UIKit
@testable import AleaKeys

/// Types on the keys of a real keyboard view, as a user does.
@MainActor
struct SecurePasswordTests {
    private let container = UIView()
    private let keyboard = AleaKeyboard(config: AleaConfig(profile: .password))

    @Test func everyCharacterIsDeliveredAsUtf8() throws {
        let password = String(String.UnicodeScalarView((0x21...0x7E).map { Unicode.Scalar($0) }))
        let buffer = try submit(password)

        #expect(buffer.count == 94)
        #expect(buffer.withBytes { Array($0) } == Array(password.utf8))
    }

    @Test func wipeZeroesThePassword() throws {
        let buffer = try submit("aB3$~")
        #expect(buffer.rawStorage.contains { $0 != 0 })

        buffer.wipe()

        #expect(buffer.count == 0)
        #expect(buffer.rawStorage.allSatisfy { $0 == 0 })
        #expect(buffer.withBytes { $0.isEmpty })
    }

    /// A string cannot be observed once created, so this verifies that the buffer does not hold or
    /// print one.
    @Test func theBufferHasNoStrings() throws {
        let buffer = try submit("aB3$~")
        #expect(Mirror(reflecting: buffer).children.allSatisfy { !($0.value is any StringProtocol) })

        var dumped = ""
        dump(buffer, to: &dumped)
        for text in [String(describing: buffer), String(reflecting: buffer), dumped] {
            #expect(!text.contains("aB3$~"))
        }
    }

    private func submit(_ password: String) throws -> AleaSecureBuffer {
        var submitted: AleaSecureBuffer?
        keyboard.startSecureEntry(in: container) { submitted = $0 }
        var page = "Letters"
        for character in password {
            let newPage = character.isLetter ? "Letters" : character.isNumber ? "Digits" : "Symbols"
            if newPage != page { try tap(newPage, in: container) }
            page = newPage
            if character.isUppercase { try tap("Shift", in: container) }
            try tap(String(character), in: container)
        }
        try tap("Confirm", in: container)
        return try #require(submitted)
    }
}
