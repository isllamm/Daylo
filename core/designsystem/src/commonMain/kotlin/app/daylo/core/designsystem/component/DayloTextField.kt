package app.daylo.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloShapes

/** A text box. The text lives in [state] (make it with rememberTextFieldState()). */
@Composable
fun DayloTextField(
    state: TextFieldState,
    placeholder: String,
    modifier: Modifier = Modifier,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.SingleLine,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
    inputTransformation: InputTransformation? = null,
) {
    val colors = Daylo.colors
    BasicTextField(
        state = state,
        modifier = modifier.fillMaxWidth(),
        inputTransformation = inputTransformation,
        textStyle = Daylo.type.body.merge(color = colors.text),
        keyboardOptions = keyboardOptions,
        onKeyboardAction = onKeyboardAction,
        lineLimits = lineLimits,
        cursorBrush = SolidColor(colors.text),
        decorator = TextFieldDecorator { innerTextField ->
            Box(
                Modifier
                    .clip(DayloShapes.input)
                    .background(colors.surfaceAlt)
                    .border(1.dp, colors.line, DayloShapes.input)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                if (state.text.isEmpty()) DayloText(placeholder, color = colors.textMuted, maxLines = 1)
                innerTextField()
            }
        },
    )
}
