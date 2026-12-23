/// Connects the state machine with the destination of the input, the UI and the events of the app.
@MainActor
final class KeyboardSession {
    var onStateChanged: (() -> Void)?
    var onEvent: ((AleaEvent) -> Void)?

    private let target: any InputTarget
    private var machine: KeyboardStateMachine

    init(config: AleaConfig, target: any InputTarget, source: (any RandomSource)? = nil) {
        self.target = target
        machine = KeyboardStateMachine(
            config: config,
            layout: LayoutSpec.layout(config.layout),
            shuffler: Shuffler(source: source ?? SystemRandomSource())
        )
    }

    var state: KeyboardState { machine.state }

    /// The keyboard appeared.
    func show() {
        handle(.show)
    }

    func press(_ key: Key) {
        handle(.press(key))
    }

    func reshuffle() {
        handle(.reshuffleRequested)
    }

    /// Erases the input. The session can still be used afterwards, starting from an empty input.
    func wipe() {
        let previousLength = target.length
        target.wipe()
        reportLength(previousLength: previousLength)
    }

    private func handle(_ event: KeyboardEvent) {
        let previousLength = target.length
        let previousState = machine.state
        let events = run(machine.handle(event))
        if machine.state != previousState { onStateChanged?() }
        events.forEach { onEvent?($0) }
        reportLength(previousLength: previousLength)
    }

    /// Returns what to report to the app, in order.
    private func run(_ effects: [KeyboardEffect]) -> [AleaEvent] {
        var effects = effects
        var events: [AleaEvent] = []
        while !effects.isEmpty {
            switch effects.removeFirst() {
            case .deliverBytes(let bytes): target.deliver(bytes)
            case .deleteLast: target.deleteLast()
            case .submit:
                guard target.submit(dismiss: true) else { continue }
                events.append(.confirmed)
                effects += machine.handle(.inputAccepted)
            case .send:
                guard target.submit(dismiss: false) else { continue }
                events.append(.sendRequested)
                effects += machine.handle(.inputAccepted)
            // Reported first, when the UI already shows the new positions.
            case .reshuffle: events.insert(.reshuffled, at: 0)
            }
        }
        return events
    }

    private func reportLength(previousLength: Int) {
        if target.length != previousLength { onEvent?(.inputChanged(length: target.length)) }
    }
}
