package io.github.omerinero.aleakeys.internal.ui

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.isOutOfBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.omerinero.aleakeys.AleaColors
import io.github.omerinero.aleakeys.AleaEvent
import io.github.omerinero.aleakeys.AleaHaptics
import io.github.omerinero.aleakeys.AleaKeyboardState
import io.github.omerinero.aleakeys.AleaShuffle
import io.github.omerinero.aleakeys.AleaTheme
import io.github.omerinero.aleakeys.internal.attach.KeyboardSession
import io.github.omerinero.aleakeys.internal.engine.ShiftState
import io.github.omerinero.aleakeys.internal.engine.TouchGuard
import io.github.omerinero.aleakeys.internal.model.Key

/** Draws the state of [session] and forwards the touches. Keys look the same while pressed. */
@Composable
internal fun Keypad(
    session: KeyboardSession,
    state: AleaKeyboardState,
    onEvent: (AleaEvent) -> Unit,
    modifier: Modifier,
) {
    val config = state.config
    val theme = config.theme
    val colors = if (isSystemInDarkTheme()) theme.darkColors else theme.lightColors
    val view = LocalView.current
    val currentOnEvent by rememberUpdatedState(onEvent)
    var keyboard by remember(session) { mutableStateOf(session.state) }

    DisposableEffect(session) {
        state.session = session
        session.onStateChanged = { keyboard = session.state }
        session.onEvent = { currentOnEvent(it) }
        // The session was created for this keyboard, so its keys are already in new positions.
        if (config.shuffle != AleaShuffle.Never) currentOnEvent(AleaEvent.Reshuffled)
        onDispose {
            if (state.session === session) state.session = null
            session.onStateChanged = null
            // Before removing the listener, so that it is told that the input is now empty.
            session.wipe()
            session.onEvent = null
        }
    }
    if (config.blockScreenCapture) {
        DisposableEffect(view) {
            val root = view.rootView
            ScreenCaptureBlocker.acquire(root)
            onDispose { ScreenCaptureBlocker.release(root) }
        }
    }

    val onPress = { key: Key ->
        if (config.haptics == AleaHaptics.Uniform) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
        session.press(key)
    }
    val touchGuard = remember(session) { TouchGuard() }
    val metrics = remember(theme) { KeyboardMetrics(theme) }
    val gap = (theme.keySpacing / 2).dp
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(colors.background))
            // Touches between keys must not reach the content behind the keyboard.
            .pointerInput(Unit) {}
            .padding(horizontal = gap, vertical = theme.keySpacing.dp),
        verticalArrangement = Arrangement.spacedBy(theme.keySpacing.dp),
    ) {
        keyboard.rows.forEach { row ->
            // Only the fixed keys follow the layout direction.
            val arrangement = if (row.hasFixedKeys) Arrangement.Start else Arrangement.Absolute.Left
            // Empty space on each side, relative to the width of a key.
            val margin = if (row.hasFixedKeys) 0f else (keyboard.columns - row.keys.size) / 2f
            // The gaps are part of the keys, so that a wide key also takes those between the keys that
            // it replaces.
            val cell = Modifier.height(metrics.keyHeight(row, keyboard).dp)
            Row(horizontalArrangement = arrangement) {
                if (margin > 0) Spacer(Modifier.weight(margin))
                row.keys.forEach { key ->
                    KeyCell(
                        key, keyboard.shift, theme, colors, touchGuard, onPress,
                        cell.weight(row.width(key).toFloat()).padding(horizontal = gap),
                    )
                }
                if (margin > 0) Spacer(Modifier.weight(margin))
            }
        }
    }
}

@Composable
private fun KeyCell(
    key: Key,
    shift: ShiftState,
    theme: AleaTheme,
    colors: AleaColors,
    touchGuard: TouchGuard,
    onPress: (Key) -> Unit,
    modifier: Modifier,
) {
    val currentKey by rememberUpdatedState(key)
    val currentOnPress by rememberUpdatedState(onPress)
    val accessibilityLabel = key.accessibilityLabel(LocalResources.current, shift)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .background(Color(colors.key), RoundedCornerShape(theme.cornerRadius.dp))
            .pointerInput(touchGuard) { detectPresses(touchGuard, { currentKey }) { currentOnPress(it) } }
            .clearAndSetSemantics {
                role = Role.Button
                contentDescription = accessibilityLabel
                onClick {
                    currentOnPress(key)
                    true
                }
            },
    ) {
        BasicText(
            text = key.label(shift),
            maxLines = 1,
            softWrap = false,
            style = TextStyle(
                color = Color(colors.label),
                fontSize = (theme.labelSize * key.labelScale).sp,
                fontFamily = theme.typeface?.let { FontFamily(it) },
                // In a right-to-left text, a parenthesis would look like the opposite one.
                textDirection = TextDirection.Ltr,
            ),
        )
    }
}

private suspend fun PointerInputScope.detectPresses(
    touchGuard: TouchGuard,
    key: () -> Key,
    onPress: (Key) -> Unit,
) = awaitEachGesture {
    val id = awaitFirstDown().id
    val pointer = id.value.toInt()
    if (!touchGuard.touchDown(pointer, key())) return@awaitEachGesture
    var isLiftedInside = false
    try {
        isLiftedInside = awaitLift(id)
    } finally {
        if (!isLiftedInside) touchGuard.touchCancelled(pointer)
    }
    if (isLiftedInside && touchGuard.touchUp(pointer, key())) onPress(key())
}

/** Returns whether the finger was lifted inside the key. */
private suspend fun AwaitPointerEventScope.awaitLift(id: PointerId): Boolean {
    while (true) {
        val change = awaitPointerEvent().changes.find { it.id == id } ?: return false
        if (change.changedToUp()) {
            change.consume()
            return true
        }
        if (change.isConsumed || change.isOutOfBounds(size, extendedTouchPadding)) return false
    }
}
