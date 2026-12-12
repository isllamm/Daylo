package app.daylo.feature.expenses.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.ui.DayloFormat
import app.daylo.core.ui.LocalAppLocale
import app.daylo.core.ui.dayMonth
import app.daylo.core.ui.dayMonthYear
import app.daylo.feature.expenses.domain.model.Category
import app.daylo.feature.expenses.presentation.resources.Res
import app.daylo.feature.expenses.presentation.resources.category_bills
import app.daylo.feature.expenses.presentation.resources.category_food
import app.daylo.feature.expenses.presentation.resources.category_fun
import app.daylo.feature.expenses.presentation.resources.category_health
import app.daylo.feature.expenses.presentation.resources.category_home
import app.daylo.feature.expenses.presentation.resources.category_none
import app.daylo.feature.expenses.presentation.resources.category_transport
import app.daylo.feature.expenses.presentation.resources.expenses_today
import app.daylo.feature.expenses.presentation.resources.expenses_yesterday
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val builtInNames: Map<String, StringResource> by lazy {
    mapOf(
        "food" to Res.string.category_food,
        "transport" to Res.string.category_transport,
        "home" to Res.string.category_home,
        "fun" to Res.string.category_fun,
        "bills" to Res.string.category_bills,
        "health" to Res.string.category_health,
    )
}

/** Built-in categories in the app's language; your own by the name you gave. */
@Composable
internal fun Category?.label(): String {
    if (this == null) return stringResource(Res.string.category_none)
    val resource = key?.let { builtInNames[it] } ?: return name
    return stringResource(resource)
}

/** The names of the built-in categories in the app's language, so a new category can't reuse one. */
@Composable
internal fun builtInLabels(): Set<String> = builtInNames.values.map { stringResource(it) }.toSet()

@Composable
internal fun Category?.color(): Color = this?.let { Color(it.colorArgb) } ?: Daylo.colors.textMuted

/** "Today", "Yesterday", "10 December", or "10 Dec 2025" for other years. */
@Composable
internal fun dayLabel(date: LocalDate, today: LocalDate): String {
    val language = LocalAppLocale.current
    return when (date) {
        today -> stringResource(Res.string.expenses_today)
        today.minus(1, DateTimeUnit.DAY) -> stringResource(Res.string.expenses_yesterday)
        else -> if (date.year == today.year) DayloFormat.dayMonth(date, language) else DayloFormat.dayMonthYear(date, language)
    }
}
