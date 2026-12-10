package app.daylo.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.daylo.core.designsystem.resources.Res
import app.daylo.core.designsystem.resources.ds_hide_password
import app.daylo.core.designsystem.resources.ds_show_password
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloShapes
import org.jetbrains.compose.resources.stringResource

/**
 * A box for a passphrase. The text is hidden; the eye button shows it.
 * The keyboard does not learn or suggest what is typed here.
 */
@Composable
fun DayloPasswordField(
    state: TextFieldState,
    placeholder: String,
    modifier: Modifier = Modifier,
    imeAction: ImeAction = ImeAction.Next,
    onKeyboardAction: KeyboardActionHandler? = null,
) {
    val colors = Daylo.colors
    var visible by rememberSaveable { mutableStateOf(false) }
    BasicSecureTextField(
        state = state,
        modifier = modifier.fillMaxWidth(),
        textStyle = Daylo.type.body.merge(color = colors.text),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction, autoCorrectEnabled = false),
        onKeyboardAction = onKeyboardAction,
        cursorBrush = SolidColor(colors.text),
        textObfuscationMode = if (visible) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
        decorator = TextFieldDecorator { innerTextField ->
            Row(
                Modifier
                    .clip(DayloShapes.input)
                    .background(colors.surfaceAlt)
                    .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(Modifier.weight(1f).padding(vertical = 10.dp)) {
                    if (state.text.isEmpty()) DayloText(placeholder, color = colors.textMuted, maxLines = 1)
                    innerTextField()
                }
                DayloIconButton(
                    icon = if (visible) DayloIcons.EyeOff else DayloIcons.Eye,
                    contentDescription = stringResource(if (visible) Res.string.ds_hide_password else Res.string.ds_show_password),
                    onClick = { visible = !visible },
                    color = colors.surfaceAlt,
                )
            }
        },
    )
}
