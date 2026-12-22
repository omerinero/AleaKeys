import Testing
import UIKit
@testable import AleaKeys

/// Behavior with the random source of the system. `ConformanceTests` covers the exact results.
@MainActor
struct KeyboardSessionTests {
    private func makeSession(
        _ config: AleaConfig,
        onSubmit: @escaping (AleaSecureBuffer) -> Void = { _ in }
    ) -> KeyboardSession {
        KeyboardSession(config: config, target: SecureTarget(length: 4...6, onSubmit: onSubmit))
    }

    private func press(_ keys: String..., in session: KeyboardSession) throws {
        for key in keys { session.press(try session.state.rows.key(key)) }
    }

    @Test func onEachKeystrokeProducesANewLayoutAfterEveryKeyPress() throws {
        let session = makeSession(AleaConfig(shuffle: .onEachKeystroke))
        for key in ["1", "2", "delete", "3", "confirm"] {
            let previous = session.state
            try press(key, in: session)
            // Two consecutive shuffles are equal by chance once in 10! (3.6 million) times.
            #expect(session.state != previous)
        }
    }

    @Test func theDefaultPolicyKeepsTheLayoutUntilReshuffled() throws {
        #expect(AleaConfig().shuffle == .onShow)
        let session = makeSession(AleaConfig())
        let initial = session.state
        try press("1", "delete", in: session)
        #expect(session.state == initial)
        session.reshuffle()
        #expect(session.state != initial)
    }

    @Test func theNewStateIsAlreadyVisibleWhenTheAppIsNotified() {
        let session = makeSession(AleaConfig())
        var drawn = session.state
        session.onStateChanged = { [unowned session] in drawn = session.state }
        session.onEvent = { [unowned session] _ in #expect(drawn == session.state) }
        session.show()
        session.reshuffle()
        #expect(drawn == session.state)
    }

    @Test func wipingErasesSubmittedBuffersAndReportsAPartialInputOnce() throws {
        var submitted: AleaSecureBuffer?
        var events: [AleaEvent] = []
        let session = makeSession(AleaConfig()) { submitted = $0 }
        try press("1", "2", "3", "4", "confirm", "5", in: session)
        let buffer = try #require(submitted)
        #expect(buffer.withBytes { $0.text } == "1234")
        session.onEvent = { events.append($0) }

        session.wipe()
        session.wipe()

        #expect(buffer.rawStorage.allSatisfy { $0 == 0 })
        #expect(events == [.inputChanged(length: 0)])
    }

    @Test(arguments: [AleaProfile.password, .message])
    func everyPageHasTheSameHeight(profile: AleaProfile) throws {
        let config = AleaConfig(profile: profile, shuffleModifierKeys: false)
        let metrics = KeyboardMetrics(theme: config.theme)
        let session = makeSession(config)
        func height() -> Double {
            session.state.rows
                .map { metrics.keyHeight(of: $0, in: session.state) + config.theme.keySpacing }
                .reduce(0, +)
        }
        let expected = height()
        for page in ["digits", "symbols", "letters"] {
            try press("page:\(page)", in: session)
            #expect(abs(height() - expected) < 0.01)
        }
    }

    @Test func anAcceptedInputInAFieldMovesTheKeysBeforeItIsReported() throws {
        var events: [AleaEvent] = []
        let config = AleaConfig(profile: .message)
        let session = KeyboardSession(config: config, target: FieldTarget(field: UITextField()))
        try press("a", in: session)
        let previous = session.state
        session.onEvent = { events.append($0) }

        try press("send", in: session)

        #expect(session.state != previous)
        #expect(events == [.reshuffled, .sendRequested])
    }
}
