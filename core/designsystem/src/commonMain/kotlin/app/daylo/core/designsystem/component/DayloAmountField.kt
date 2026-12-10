package app.daylo.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.daylo.core.designsystem.resources.Res
import app.daylo.core.designsystem.resources.ds_amount
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloShapes
import org.jetbrains.compose.resources.stringResource

/** Decimal marks people type: "." on most keyboards, "," on some, "٫" on Arabic ones. */
const val DAYLO_DECIMAL_MARKS = ".,٫"

/** At most this many digits before the decimal mark (up to 999,999,999). */
const val DAYLO_AMOUNT_MAX_DIGITS = 9

/** True for text an amount field accepts while typing: digits in any script, one decimal mark, two decimals. */
fun isDayloAmountText(text: CharSequence): Boolean {
    val mark = text.indexOfFirst { it in DAYLO_DECIMAL_MARKS }
    val whole = if (mark < 0) text else text.subSequence(0, mark)
    val decimals = if (mark < 0) "" else text.subSequence(mark + 1, text.length)
    return whole.length <= DAYLO_AMOUNT_MAX_DIGITS &&
        whole.all { it.isDigit() } &&
        decimals.length <= 2 &&
        decimals.all { it.isDigit() }
}

private val AmountInput = InputTransformation {
    if (!isDayloAmountText(asCharSequence())) revertAllChanges()
}

/**
 * A big money box: the number in large type and the [currency] after it.
 * It only takes numbers with up to two decimals; read the text with the app's money parser.
 */
@Composable
fun DayloAmountField(
    state: TextFieldState,
    currency: String,
    modifier: Modifier = Modifier,
    placeholder: String = "0",
    imeAction: ImeAction = ImeAction.Next,
) {
    val colors = Daylo.colors
    val label = stringResource(Res.string.ds_amount)
    BasicTextField(
        state = state,
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = label },
        inputTransformation = AmountInput,
        textStyle = Daylo.type.display.merge(color = colors.text),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = imeAction),
        lineLimits = TextFieldLineLimits.SingleLine,
        cursorBrush = SolidColor(colors.text),
        decorator = { innerTextField ->
            Row(
                Modifier
                    .clip(DayloShapes.input)
                    .background(colors.surfaceAlt)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    if (state.text.isEmpty()) {
                        DayloText(placeholder, style = Daylo.type.display, color = colors.textMuted, maxLines = 1)
                    }
                    innerTextField()
                }
                DayloText(currency, style = Daylo.type.heading, color = colors.textMuted, maxLines = 1)
            }
        },
    )
}
