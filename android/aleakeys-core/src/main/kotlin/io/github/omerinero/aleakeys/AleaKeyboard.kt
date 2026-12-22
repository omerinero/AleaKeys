package io.github.omerinero.aleakeys

import android.view.ViewGroup
import android.widget.EditText
import io.github.omerinero.aleakeys.internal.attach.FieldTarget
import io.github.omerinero.aleakeys.internal.attach.FieldPresenter
import io.github.omerinero.aleakeys.internal.attach.InputTarget
import io.github.omerinero.aleakeys.internal.attach.KeyboardSession
import io.github.omerinero.aleakeys.internal.ui.KeyboardView
import io.github.omerinero.aleakeys.internal.attach.SecureTarget

/**
 * In-app keyboard whose keys are placed in random positions.
 *
 * An instance drives one input at a time; starting a new one detaches the previous one.
 * Must be used from the main thread. Nothing is shown until [attachTo] or [startSecureEntry] is called.
 *
 * @property config The configuration given on creation.
 */
public class AleaKeyboard(public val config: AleaConfig = AleaConfig()) {
    /** Called on the main thread for every [AleaEvent]. Events never contain the entered characters. */
    public var onEvent: ((AleaEvent) -> Unit)? = null

    private var session: KeyboardSession? = null
    private var stop: (() -> Unit)? = null

    /**
     * Field mode: the keyboard replaces the system keyboard of [editText] and writes into it.
     *
     * It is shown at the bottom of the window while the field is focused, and hidden on back press
     * or focus loss. While it is shown, it sets the `OnKeyListener` of [editText] to catch the back
     * button, and clears it when hidden: do not set your own on that field.
     */
    public fun attachTo(editText: EditText) {
        lateinit var presenter: FieldPresenter
        val session = start(FieldTarget(editText) { presenter.dismiss() })
        presenter = FieldPresenter(editText, KeyboardView(editText.context, session, config))
        presenter.start()
        stop = presenter::stop
    }

    /**
     * Secure mode: shows the keyboard inside [container] and delivers the input as wipeable bytes.
     *
     * @param length Accepted input length. Confirming a shorter input does nothing.
     * @param onSubmit Receives the input. Call [AleaSecureBuffer.wipe] on it as soon as it has been
     * used. It is also wiped when the keyboard is detached or leaves the window.
     */
    public fun startSecureEntry(
        container: ViewGroup,
        length: IntRange = config.profile.defaultLength,
        onSubmit: (AleaSecureBuffer) -> Unit,
    ) {
        val session = start(SecureTarget(length, onSubmit))
        val view = KeyboardView(container.context, session, config)
        container.addView(
            view,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT),
        )
        stop = { container.removeView(view) }
    }

    /** Moves the keys to new random positions. */
    public fun reshuffle() {
        session?.reshuffle()
    }

    /** Removes the keyboard and wipes every buffer it created. */
    public fun detach() {
        // Cleared first because wiping the input sends an event, whose handler may use this keyboard.
        val stop = stop
        val session = session
        this.stop = null
        this.session = null
        stop?.invoke()
        session?.wipe()
    }

    private fun start(target: InputTarget): KeyboardSession {
        detach()
        return KeyboardSession(config, target).also {
            it.onEvent = { event -> onEvent?.invoke(event) }
            session = it
        }
    }
}
