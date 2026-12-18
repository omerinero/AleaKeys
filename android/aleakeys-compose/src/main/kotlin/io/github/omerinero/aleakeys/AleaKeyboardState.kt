package io.github.omerinero.aleakeys

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import io.github.omerinero.aleakeys.internal.attach.KeyboardSession

/** Controls a keyboard composable. Use one state per keyboard. */
@Stable
public class AleaKeyboardState(public val config: AleaConfig = AleaConfig()) {
    internal var session: KeyboardSession? = null

    /** Moves the keys to new random positions. */
    public fun reshuffle() {
        session?.reshuffle()
    }
}

@Composable
public fun rememberAleaKeyboardState(config: AleaConfig = AleaConfig()): AleaKeyboardState =
    remember(config) { AleaKeyboardState(config) }
