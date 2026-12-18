package io.github.omerinero.aleakeys

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.InterceptPlatformTextInput
import io.github.omerinero.aleakeys.internal.attach.KeyboardSession
import io.github.omerinero.aleakeys.internal.attach.SecureTarget
import io.github.omerinero.aleakeys.internal.attach.TextFieldStateTarget
import io.github.omerinero.aleakeys.internal.ui.Keypad
import kotlinx.coroutines.awaitCancellation

/**
 * Secure mode: delivers the input as wipeable bytes.
 *
 * @param length Accepted input length. Confirming a shorter input does nothing.
 * @param onSubmit Receives the input. Call [AleaSecureBuffer.wipe] on it as soon as it has been used.
 * It is also wiped when the keyboard leaves the composition.
 */
@Composable
public fun AleaSecureKeyboard(
    modifier: Modifier = Modifier,
    state: AleaKeyboardState = rememberAleaKeyboardState(),
    length: IntRange = state.config.profile.defaultLength,
    onEvent: (AleaEvent) -> Unit = {},
    onSubmit: (AleaSecureBuffer) -> Unit,
) {
    val currentOnSubmit by rememberUpdatedState(onSubmit)
    val session = remember(state, length) {
        KeyboardSession(state.config, SecureTarget(length) { currentOnSubmit(it) })
    }
    Keypad(session, state, onEvent, modifier)
}

/**
 * Field mode: writes into [textFieldState]. Show it while the text field is focused, and wrap the
 * text field in [WithoutSystemKeyboard].
 */
@Composable
public fun AleaFieldKeyboard(
    textFieldState: TextFieldState,
    modifier: Modifier = Modifier,
    state: AleaKeyboardState = rememberAleaKeyboardState(),
    onEvent: (AleaEvent) -> Unit = {},
) {
    val session = remember(state, textFieldState) {
        KeyboardSession(state.config, TextFieldStateTarget(textFieldState))
    }
    Keypad(session, state, onEvent, modifier)
}

/** Prevents the text fields in [content] from opening the system keyboard. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
public fun WithoutSystemKeyboard(content: @Composable () -> Unit) {
    InterceptPlatformTextInput(interceptor = { _, _ -> awaitCancellation() }, content = content)
}
