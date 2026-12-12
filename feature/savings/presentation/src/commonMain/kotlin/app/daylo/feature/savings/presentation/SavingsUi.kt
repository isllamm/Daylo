package app.daylo.feature.savings.presentation

import androidx.compose.runtime.Composable
import app.daylo.core.designsystem.component.LocalDayloNumbers
import app.daylo.core.ui.DayloFormat
import app.daylo.core.ui.LocalAppLocale
import app.daylo.core.ui.dayMonthYear
import app.daylo.core.ui.moneyTextShort
import app.daylo.feature.savings.domain.model.SavingsGoal
import app.daylo.feature.savings.domain.rules.SavingsMath
import app.daylo.feature.savings.presentation.resources.Res
import app.daylo.feature.savings.presentation.resources.savings_by_date
import app.daylo.feature.savings.presentation.resources.savings_of_target
import app.daylo.feature.savings.presentation.resources.savings_percent_sign
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** "42%" (or "٤٢٪" in Arabic). */
@Composable
internal fun percentText(goal: SavingsGoal): String =
    LocalDayloNumbers.current(SavingsMath.percent(goal).toLong()) + stringResource(Res.string.savings_percent_sign)

/** "of EGP 9,000". */
@Composable
internal fun ofTargetText(goal: SavingsGoal): String =
    stringResource(Res.string.savings_of_target, moneyTextShort(goal.target))

/** "By 10 Jun 2027". */
@Composable
internal fun byDateText(date: LocalDate): String =
    stringResource(Res.string.savings_by_date, DayloFormat.dayMonthYear(date, LocalAppLocale.current))
