import Testing
import UIKit
@testable import AleaKeys

/// Runs every case of `test-resources/`, which both platforms must pass.
@MainActor
struct ConformanceTests {
    @Test func shuffle() throws {
        struct Case: Decodable {
            let name: String
            let randomBytes: String
            let count: Int
            let expected: [Int]
            let unusedBytes: Int
        }
        for vector: Case in try readCases("shuffle") {
            let source = ReplaySource(vector.randomBytes)
            #expect(Shuffler(source: source).shuffle(Array(0..<vector.count)) == vector.expected, "\(vector.name)")
            #expect(source.remaining == vector.unusedBytes, "\(vector.name)")
        }
    }

    @Test(arguments: ["policies", "pages", "shift", "modifiers-space", "delete", "accepted-input", "top-bar"])
    func stateMachine(file: String) throws {
        for vector: MachineCase in try readCases(file) {
            let source = ReplaySource(vector.randomBytes)
            let config = try vector.config.config
            var machine = KeyboardStateMachine(
                config: config, layout: LayoutSpec.layout(config.layout), shuffler: Shuffler(source: source)
            )
            #expect(StateVector(machine.state) == vector.initialState, "\(vector.name)")
            for (index, step) in vector.steps.enumerated() {
                let effects = machine.handle(try step.event.event(in: machine.state))
                #expect(try effects == step.effects.map { try $0.effect }, "\(vector.name), step \(index)")
                #expect(StateVector(machine.state) == step.state, "\(vector.name), step \(index)")
            }
            #expect(source.remaining == vector.unusedBytes, "\(vector.name)")
        }
    }

    @Test func secureBuffers() throws {
        let file: SecureBufferFile = try readTestResource("secure-buffer.json")
        try #require(!file.buffers.isEmpty)
        for vector in file.buffers {
            let buffer = AleaSecureBuffer(capacity: vector.capacity)
            for (index, step) in vector.steps.enumerated() {
                let accepted: Bool?
                switch step.operation {
                case "append": accepted = buffer.append(bytes(try #require(step.bytes)))
                case "removeLast": accepted = buffer.removeLast()
                default:
                    try #require(step.operation == "wipe")
                    buffer.wipe()
                    accepted = nil
                }
                #expect(accepted == step.accepted, "\(vector.name), step \(index)")
                #expect(buffer.withBytes { $0.hex } == step.content, "\(vector.name), step \(index)")
                #expect(buffer.rawStorage.hex == step.storage, "\(vector.name), step \(index)")
            }
        }
    }

    @Test func secureEntries() throws {
        let file: SecureBufferFile = try readTestResource("secure-buffer.json")
        try #require(!file.entries.isEmpty)
        for vector in file.entries {
            let source = ReplaySource(vector.randomBytes)
            var submitted: [AleaSecureBuffer] = []
            var submissions: [String] = []
            var events: [String] = []
            let target = SecureTarget(length: vector.length[0]...vector.length[1]) { buffer in
                submitted.append(buffer)
                submissions.append(buffer.withBytes { $0.hex })
            }
            let session = KeyboardSession(config: try vector.config.config, target: target, source: source)
            session.onEvent = { events.append(describe($0)) }

            for id in vector.presses { session.press(try session.state.rows.key(id)) }
            session.wipe()

            #expect(submissions == vector.submissions, "\(vector.name)")
            #expect(events == vector.events, "\(vector.name)")
            #expect(source.remaining == 0, "\(vector.name)")
            #expect(submitted.allSatisfy { $0.rawStorage.allSatisfy { $0 == 0 } }, "\(vector.name)")
        }
    }

    @Test func touchGuard() throws {
        struct Case: Decodable {
            struct Step: Decodable {
                let action: String
                let pointer: Int
                let key: String?
                let expected: Bool?
            }

            let name: String
            let steps: [Step]
        }
        for vector: Case in try readCases("touch-guard") {
            let guardian = TouchGuard()
            for (index, step) in vector.steps.enumerated() {
                let key = step.key.map(makeKey)
                let result: Bool?
                switch step.action {
                case "down": result = guardian.touchDown(pointer: step.pointer, key: try #require(key))
                case "hold": result = guardian.touchHeld(pointer: step.pointer, key: key)
                case "up": result = guardian.touchUp(pointer: step.pointer, key: key)
                default:
                    try #require(step.action == "cancel")
                    guardian.touchCancelled(pointer: step.pointer)
                    result = nil
                }
                #expect(result == step.expected, "\(vector.name), step \(index)")
            }
        }
    }

    @Test func numerals() throws {
        struct Case: Decodable {
            let locale: String
            let numerals: String
            let digits: String
        }
        for vector: Case in try readCases("numerals") {
            let setting = try find(vector.numerals, in: [AleaNumerals.automatic, .latin])
            // `Locale(identifier:)` does not read the numbering system of these identifiers.
            let locale = Locale(components: Locale.Components(identifier: vector.locale))
            let numerals = Numerals(setting, locale: locale)
            let digits = (0...9).map { numerals.localize("\($0)") }.joined()
            #expect(digits == vector.digits, "\(vector.locale)")
            for text in ["a", "$", "123"] { #expect(numerals.localize(text) == text, "\(vector.locale)") }
        }
    }

    @Test func fieldDelete() throws {
        struct Case: Decodable {
            let name: String
            let text: String
            let selection: [Int]
            let expected: String
        }
        for vector: Case in try readCases("field-delete") {
            let range = NSRange(location: vector.selection[0], length: vector.selection[1] - vector.selection[0])
            let textView = UITextView()
            textView.text = vector.text
            textView.selectedRange = range
            try #require(textView.selectedRange == range, "\(vector.name)")
            FieldTarget(field: textView).deleteLast()
            #expect(textView.text == vector.expected, "\(vector.name)")
        }
    }

    private func readCases<Case: Decodable>(_ file: String) throws -> [Case] {
        let cases = try (readTestResource("\(file).json") as CaseFile<Case>).cases
        try #require(!cases.isEmpty)
        return cases
    }

    private func describe(_ event: AleaEvent) -> String {
        switch event {
        case .inputChanged(let length): "inputChanged:\(length)"
        case .reshuffled: "reshuffled"
        case .confirmed: "confirmed"
        case .sendRequested: "sendRequested"
        }
    }

    private func makeKey(_ text: String) -> Key {
        let value = Array(text.utf8)
        return Key(
            role: text == "delete" ? .delete : .character, value: value, shiftedValue: value, display: text, shiftedDisplay: text,
            page: nil, width: 1, isShufflable: true
        )
    }
}

private func bytes(_ hex: String) -> [UInt8] {
    let digits = Array(hex.utf8)
    return stride(from: 0, to: digits.count, by: 2).map { UInt8(digits[$0..<$0 + 2].text, radix: 16)! }
}

private final class ReplaySource: RandomSource {
    private let content: [UInt8]
    private var used = 0

    init(_ hex: String) {
        content = bytes(hex)
    }

    var remaining: Int { content.count - used }

    func nextByte() -> UInt8 {
        defer { used += 1 }
        return content[used]
    }
}

private struct CaseFile<Case: Decodable>: Decodable {
    let cases: [Case]
}

private struct MachineCase: Decodable {
    struct Step: Decodable {
        let event: EventVector
        let effects: [EffectVector]
        let state: StateVector
    }

    let name: String
    let config: ConfigVector
    let randomBytes: String
    let initialState: StateVector
    let steps: [Step]
    let unusedBytes: Int
}

private struct SecureBufferFile: Decodable {
    struct Buffer: Decodable {
        struct Step: Decodable {
            let operation: String
            let bytes: String?
            let accepted: Bool?
            let content: String
            let storage: String
        }

        let name: String
        let capacity: Int
        let steps: [Step]
    }

    struct Entry: Decodable {
        let name: String
        let config: ConfigVector
        let length: [Int]
        let randomBytes: String
        let presses: [String]
        let submissions: [String]
        let events: [String]
    }

    let buffers: [Buffer]
    let entries: [Entry]
}

private struct ConfigVector: Decodable {
    let profile, layout, shuffle, actionKey: String
    let shuffleModifierKeys, showSpaceKey, shuffleSpace, showNewlineKey, showReshuffleKey: Bool
    let reshuffleKeyPosition: String?

    var config: AleaConfig {
        get throws {
            AleaConfig(
                profile: try find(profile, in: AleaProfile.allCases),
                layout: try find(layout, in: [AleaLayout.numeric, .alphanumeric]),
                shuffle: try find(shuffle, in: AleaShuffle.allCases),
                shuffleModifierKeys: shuffleModifierKeys,
                showSpaceKey: showSpaceKey,
                shuffleSpace: shuffleSpace,
                showNewlineKey: showNewlineKey,
                showReshuffleKey: showReshuffleKey,
                actionKey: try find(actionKey, in: [AleaActionKey.confirm, .send]),
                reshuffleKeyPosition: try find(
                    reshuffleKeyPosition ?? "inline", in: [AleaReshuffleKeyPosition.inline, .top]
                )
            )
        }
    }
}

private func find<Value>(_ name: String, in values: [Value]) throws -> Value {
    let index = try #require(values.firstIndex { "\($0)" == name }, "\(name)")
    return values[index]
}

private struct StateVector: Decodable, Equatable {
    let page, shift: String
    let rows: [[String]]
    let fixedRows: [Int]
    let maximumRowCount: Int
    let hasTopBar: Bool?

    init(_ state: KeyboardState) {
        page = state.page.rawValue
        shift = state.shift.rawValue
        rows = state.rows.map { $0.keys.map(\.id) }
        fixedRows = state.rows.indices.filter { state.rows[$0].hasFixedKeys }
        maximumRowCount = state.maximumRowCount
        // The vectors leave it out when it is false.
        hasTopBar = state.hasTopBar ? true : nil
    }
}

private struct EventVector: Decodable {
    let type: String
    let key: String?
    let page: String?

    func event(in state: KeyboardState) throws -> KeyboardEvent {
        switch type {
        case "show": return .show
        case "keyPressed": return .keyPressed(try state.rows.key(try #require(key)))
        case "shift": return .shift
        case "pageSwitch": return .pageSwitch(try #require(page.flatMap(PageId.init)))
        case "delete": return .delete
        case "confirm": return .confirm
        case "inputAccepted": return .inputAccepted
        default: return try #require(type == "reshuffleRequested" ? .reshuffleRequested : nil)
        }
    }
}

private struct EffectVector: Decodable {
    let type: String
    let bytes: String?

    var effect: KeyboardEffect {
        get throws {
            switch type {
            case "deliverBytes": .deliverBytes(AleaKeysTests.bytes(try #require(bytes)))
            case "deleteLast": .deleteLast
            case "reshuffle": .reshuffle
            case "submit": .submit
            default: try #require(type == "send" ? .send : nil)
            }
        }
    }
}
