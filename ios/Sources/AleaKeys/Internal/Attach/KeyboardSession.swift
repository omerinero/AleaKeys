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
        var events: [AleaEvent] = []
        let effects = machine.handle(event)
        for effect in effects {
            switch effect {
            case .deliverBytes(let bytes): target.deliver(bytes)
            case .deleteLast: target.deleteLast()
            case .submit: if target.submit(dismiss: true) { events.append(.confirmed) }
            case .send: if target.submit(dismiss: false) { events.append(.sendRequested) }
            // Reported first, when the UI already shows the new positions.
            case .reshuffle: events.insert(.reshuffled, at: 0)
            }
        }
        if machine.state != previousState { onStateChanged?() }
        events.forEach { onEvent?($0) }
        reportLength(previousLength: previousLength)
    }

    private func reportLength(previousLength: Int) {
        if target.length != previousLength { onEvent?(.inputChanged(length: target.length)) }
    }
}
