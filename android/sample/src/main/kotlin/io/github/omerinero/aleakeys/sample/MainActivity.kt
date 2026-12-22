package io.github.omerinero.aleakeys.sample

import android.os.Bundle
import android.text.InputType
import android.widget.EditText
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.omerinero.aleakeys.AleaConfig
import io.github.omerinero.aleakeys.AleaEvent
import io.github.omerinero.aleakeys.AleaFieldKeyboard
import io.github.omerinero.aleakeys.AleaKeyboard
import io.github.omerinero.aleakeys.AleaProfile
import io.github.omerinero.aleakeys.AleaReshuffleKeyPosition
import io.github.omerinero.aleakeys.AleaSecureKeyboard
import io.github.omerinero.aleakeys.AleaShuffle
import io.github.omerinero.aleakeys.WithoutSystemKeyboard
import io.github.omerinero.aleakeys.rememberAleaKeyboardState

/** Applied to every keyboard of the sample. Change it to compare the policies. */
private val shuffle = AleaShuffle.OnShow

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        actionBar?.hide()
        setContent { SampleScreen() }
    }
}

@Composable
private fun SampleScreen() {
    val foreground = if (isSystemInDarkTheme()) Color.White else Color.Black
    val focusManager = LocalFocusManager.current
    val message = rememberTextFieldState()
    var isWritingMessage by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Enter a 4 to 6 digit PIN") }

    Column(
        modifier = Modifier.fillMaxSize().systemBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Field mode with Views: the keyboard shows and hides itself.
        AleaEditText(
            hint = "PIN",
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD,
            config = AleaConfig(AleaProfile.Pin, shuffle = shuffle),
        )
        AleaEditText(
            hint = "Password",
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            config = AleaConfig(AleaProfile.Password, shuffle = shuffle),
        )

        // Field mode with Compose: the app decides when to show the keyboard.
        WithoutSystemKeyboard {
            BasicTextField(
                state = message,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .onFocusChanged { isWritingMessage = it.isFocused }
                    .semantics { contentDescription = "Message" }
                    .border(1.dp, foreground.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                    .padding(12.dp),
                textStyle = TextStyle(color = foreground, fontSize = 18.sp),
                cursorBrush = SolidColor(foreground),
                lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 3),
                decorator = { field ->
                    if (message.text.isEmpty()) {
                        BasicText("Message", style = TextStyle(foreground.copy(alpha = 0.5f), 18.sp))
                    }
                    field()
                },
            )
        }

        BasicText(status, style = TextStyle(color = foreground, fontSize = 18.sp))

        if (isWritingMessage) {
            BackHandler { focusManager.clearFocus() }
            Spacer(Modifier.weight(1f))
            AleaFieldKeyboard(
                textFieldState = message,
                state = rememberAleaKeyboardState(AleaConfig(AleaProfile.Message, shuffle = shuffle)),
                onEvent = {
                    if (it == AleaEvent.SendRequested) {
                        status = "Message sent (${message.text.length} characters)"
                        message.clearText()
                    }
                },
            )
        } else {
            PinPad(foreground, onStatusChange = { status = it })
        }
    }
}

@Composable
private fun AleaEditText(hint: String, inputType: Int, config: AleaConfig) {
    AndroidView(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        factory = { context ->
            EditText(context).apply {
                this.hint = hint
                this.inputType = inputType
                AleaKeyboard(config).attachTo(this)
            }
        },
    )
}

/** Secure mode: the PIN is delivered as wipeable bytes and never becomes a string. */
@Composable
private fun ColumnScope.PinPad(foreground: Color, onStatusChange: (String) -> Unit) {
    var pinLength by remember { mutableIntStateOf(0) }
    Row(
        modifier = Modifier.semantics { contentDescription = "$pinLength digits entered" },
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        repeat(6) { index ->
            val alpha = if (index < pinLength) 1f else 0.2f
            Box(Modifier.size(14.dp).background(foreground.copy(alpha = alpha), CircleShape))
        }
    }
    Spacer(Modifier.weight(1f))
    AleaSecureKeyboard(
        state = rememberAleaKeyboardState(
            AleaConfig(
                AleaProfile.Pin,
                shuffle = shuffle,
                showReshuffleKey = true,
                reshuffleKeyPosition = AleaReshuffleKeyPosition.Top,
            ),
        ),
        onEvent = { if (it is AleaEvent.InputChanged) pinLength = it.length },
        onSubmit = { pin ->
            // A real app would verify the bytes here.
            onStatusChange("PIN received (${pin.size} digits)")
            pin.wipe()
        },
    )
}
