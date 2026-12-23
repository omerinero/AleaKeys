package io.github.omerinero.aleakeys.internal.attach

import io.github.omerinero.aleakeys.AleaConfig
import io.github.omerinero.aleakeys.AleaEvent
import io.github.omerinero.aleakeys.internal.InternalAleaKeysApi
import io.github.omerinero.aleakeys.internal.engine.KeyboardEffect
import io.github.omerinero.aleakeys.internal.engine.KeyboardEvent
import io.github.omerinero.aleakeys.internal.engine.KeyboardState
import io.github.omerinero.aleakeys.internal.engine.KeyboardStateMachine
import io.github.omerinero.aleakeys.internal.engine.RandomSource
import io.github.omerinero.aleakeys.internal.engine.Shuffler
import io.github.omerinero.aleakeys.internal.engine.SystemRandomSource
import io.github.omerinero.aleakeys.internal.model.Key
import io.github.omerinero.aleakeys.internal.spec.LayoutSpec

/** Connects the state machine with the destination of the input, the UI and the events of the app. */
@InternalAleaKeysApi
public class KeyboardSession(
    config: AleaConfig,
    private val target: InputTarget,
    source: RandomSource? = null,
) {
    private val machine =
        KeyboardStateMachine(config, LayoutSpec.layout(config.layout), Shuffler(source ?: SystemRandomSource()))

    public val state: KeyboardState get() = machine.state
    public var onStateChanged: (() -> Unit)? = null
    public var onEvent: ((AleaEvent) -> Unit)? = null

    /** The keyboard appeared. */
    public fun show(): Unit = handle(KeyboardEvent.Show)

    public fun press(key: Key): Unit = handle(KeyboardEvent.press(key))

    public fun reshuffle(): Unit = handle(KeyboardEvent.ReshuffleRequested)

    /** Erases the input. The session can still be used afterwards, starting from an empty input. */
    public fun wipe() {
        val previousLength = target.length
        target.wipe()
        reportLength(previousLength)
    }

    private fun handle(event: KeyboardEvent) {
        val previousLength = target.length
        val previousState = machine.state
        val events = mutableListOf<AleaEvent>()
        val effects = ArrayDeque(machine.handle(event))
        // Accepting the input is another event of the machine, whose effects run in this same pass.
        fun submit(dismiss: Boolean, accepted: AleaEvent) {
            if (!target.submit(dismiss)) return
            events += accepted
            effects += machine.handle(KeyboardEvent.InputAccepted)
        }
        while (effects.isNotEmpty()) {
            val effect = effects.removeFirst()
            when (effect) {
                is KeyboardEffect.DeliverBytes -> target.deliver(effect.bytes)
                KeyboardEffect.DeleteLast -> target.deleteLast()
                KeyboardEffect.Submit -> submit(dismiss = true, AleaEvent.Confirmed)
                KeyboardEffect.Send -> submit(dismiss = false, AleaEvent.SendRequested)
                // Reported first, when the UI already shows the new positions.
                KeyboardEffect.Reshuffle -> events.add(0, AleaEvent.Reshuffled)
            }
        }
        if (machine.state != previousState) onStateChanged?.invoke()
        events.forEach { onEvent?.invoke(it) }
        reportLength(previousLength)
    }

    private fun reportLength(previousLength: Int) {
        if (target.length != previousLength) onEvent?.invoke(AleaEvent.InputChanged(target.length))
    }
}
