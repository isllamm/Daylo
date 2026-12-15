package app.daylo.feature.today.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.common.Money
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloIcon
import app.daylo.core.designsystem.component.DayloIconButton
import app.daylo.core.designsystem.component.DayloIconSquare
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloProgressBar
import app.daylo.core.designsystem.component.DayloScreenHeader
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTile
import app.daylo.core.designsystem.component.LocalDayloNumbers
import app.daylo.core.designsystem.component.LocalDayloToast
import app.daylo.core.designsystem.component.LocalTabBarInset
import app.daylo.core.designsystem.component.dayloTimeText
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.ui.CollectEffects
import app.daylo.core.ui.DayloFormat
import app.daylo.core.ui.LocalAppLocale
import app.daylo.core.ui.moneyText
import app.daylo.core.ui.moneyTextShort
import app.daylo.feature.bills.api.BillDue
import app.daylo.feature.medicine.api.DoseStatus
import app.daylo.feature.medicine.api.MedicineDay
import app.daylo.feature.prayer.api.PrayerDaySummary
import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.reading.api.BookNow
import app.daylo.feature.reading.api.ReadingDefaults
import app.daylo.feature.today.presentation.resources.Res
import app.daylo.feature.today.presentation.resources.today_add_medicine
import app.daylo.feature.today.presentation.resources.today_add_water
import app.daylo.feature.today.presentation.resources.today_add_water_label
import app.daylo.feature.today.presentation.resources.today_assistant
import app.daylo.feature.today.presentation.resources.today_bill_due_in_days
import app.daylo.feature.today.presentation.resources.today_bill_due_today
import app.daylo.feature.today.presentation.resources.today_bill_due_tomorrow
import app.daylo.feature.today.presentation.resources.today_bill_overdue_days
import app.daylo.feature.today.presentation.resources.today_bill_paid
import app.daylo.feature.today.presentation.resources.today_bills_more
import app.daylo.feature.today.presentation.resources.today_bills_soon
import app.daylo.feature.today.presentation.resources.today_dose_taken
import app.daylo.feature.today.presentation.resources.today_greeting_afternoon
import app.daylo.feature.today.presentation.resources.today_greeting_evening
import app.daylo.feature.today.presentation.resources.today_greeting_morning
import app.daylo.feature.today.presentation.resources.today_greeting_night
import app.daylo.feature.today.presentation.resources.today_mark_paid
import app.daylo.feature.today.presentation.resources.today_mark_paid_label
import app.daylo.feature.today.presentation.resources.today_medicine
import app.daylo.feature.today.presentation.resources.today_medicine_all_done
import app.daylo.feature.today.presentation.resources.today_medicine_count
import app.daylo.feature.today.presentation.resources.today_medicine_empty
import app.daylo.feature.today.presentation.resources.today_medicine_next
import app.daylo.feature.today.presentation.resources.today_medicine_none_today
import app.daylo.feature.today.presentation.resources.today_money
import app.daylo.feature.today.presentation.resources.today_no_bills_soon
import app.daylo.feature.today.presentation.resources.today_notifications_off_body
import app.daylo.feature.today.presentation.resources.today_notifications_off_title
import app.daylo.feature.today.presentation.resources.today_prayer
import app.daylo.feature.today.presentation.resources.today_prayer_asr
import app.daylo.feature.today.presentation.resources.today_prayer_dhuhr
import app.daylo.feature.today.presentation.resources.today_prayer_fajr
import app.daylo.feature.today.presentation.resources.today_prayer_isha
import app.daylo.feature.today.presentation.resources.today_prayer_maghrib
import app.daylo.feature.today.presentation.resources.today_prayer_next
import app.daylo.feature.today.presentation.resources.today_prayer_progress
import app.daylo.feature.today.presentation.resources.today_prayer_sunrise
import app.daylo.feature.today.presentation.resources.today_reading
import app.daylo.feature.today.presentation.resources.today_reading_more
import app.daylo.feature.today.presentation.resources.today_reading_more_label
import app.daylo.feature.today.presentation.resources.today_reading_page
import app.daylo.feature.today.presentation.resources.today_reading_page_of
import app.daylo.feature.today.presentation.resources.today_refill
import app.daylo.feature.today.presentation.resources.today_separator
import app.daylo.feature.today.presentation.resources.today_settings
import app.daylo.feature.today.presentation.resources.today_take
import app.daylo.feature.today.presentation.resources.today_take_label
import app.daylo.feature.today.presentation.resources.today_turn_on
import app.daylo.feature.today.presentation.resources.today_water
import app.daylo.feature.today.presentation.resources.today_water_added
import app.daylo.feature.today.presentation.resources.today_water_progress
import app.daylo.feature.today.domain.rules.Greeting
import org.koin.compose.viewmodel.koinViewModel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val QUICK_WATER_ML = 250

/** Connects the ViewModel to the screen. Navigation is passed in, so this feature knows no other feature. */
@Composable
fun TodayRoute(
    onOpenAssistant: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPrayer: () -> Unit,
    onOpenMedicine: () -> Unit,
    onAddMedicine: () -> Unit,
    onOpenWater: () -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenBills: () -> Unit,
    onOpenReading: () -> Unit,
    viewModel: TodayViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalDayloToast.current
    val numbers = LocalDayloNumbers.current
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onIntent(TodayIntent.Refresh) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            TodayEffect.OpenAssistant -> onOpenAssistant()
            TodayEffect.OpenSettings -> onOpenSettings()
            TodayEffect.OpenPrayer -> onOpenPrayer()
            TodayEffect.OpenMedicine -> onOpenMedicine()
            TodayEffect.AddMedicine -> onAddMedicine()
            TodayEffect.OpenWater -> onOpenWater()
            is TodayEffect.DoseTaken -> toast.show(getString(Res.string.today_dose_taken, effect.name))
            is TodayEffect.WaterAdded -> toast.show(getString(Res.string.today_water_added, numbers(effect.amountMl.toLong())))
            TodayEffect.OpenExpenses -> onOpenExpenses()
            TodayEffect.OpenBills -> onOpenBills()
            TodayEffect.BillPaid -> toast.show(getString(Res.string.today_bill_paid))
            TodayEffect.OpenReading -> onOpenReading()
        }
    }
    TodayScreen(state, viewModel::onIntent)
}

@Composable
fun TodayScreen(
    state: TodayState,
    onIntent: (TodayIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val language = LocalAppLocale.current
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = LocalTabBarInset.current + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            DayloScreenHeader(
                title = stringResource(state.greeting.text()),
                overline = state.date?.let { DayloFormat.longDate(it, language) },
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DayloIconButton(
                            icon = DayloIcons.Sparkle,
                            contentDescription = stringResource(Res.string.today_assistant),
                            onClick = { onIntent(TodayIntent.OpenAssistant) },
                        )
                        DayloIconButton(
                            icon = DayloIcons.Settings,
                            contentDescription = stringResource(Res.string.today_settings),
                            onClick = { onIntent(TodayIntent.OpenSettings) },
                        )
                    }
                },
            )
        }
        if (state.notificationsOff && state.medicine?.hasMedicines == true) {
            item { NotificationsOffCard(onTurnOn = { onIntent(TodayIntent.TurnOnNotifications) }) }
        }
        state.prayer?.let { prayer -> item { PrayerTile(prayer, onOpen = { onIntent(TodayIntent.OpenPrayer) }) } }
        state.medicine?.let { medicine -> item { MedicineTile(medicine, onIntent) } }
        state.water?.let { water ->
            item {
                WaterTile(
                    totalMl = water.totalMl,
                    goalMl = water.goalMl,
                    onOpen = { onIntent(TodayIntent.OpenWater) },
                    onAdd = { onIntent(TodayIntent.AddWater(QUICK_WATER_ML)) },
                )
            }
        }
        val spent = state.monthSpend
        val today = state.date
        if (spent != null && today != null) {
            item { MoneyTile(spent, state.billsDue, state.payingBills, today, onIntent) }
        }
        state.readingNow?.let { book -> item { ReadingTile(book, state.readingBusy, onIntent) } }
    }
}

@Composable
private fun PrayerTile(prayer: PrayerDaySummary, onOpen: () -> Unit) {
    val numbers = LocalDayloNumbers.current
    val language = LocalAppLocale.current
    val isArabic = language.lowercase().startsWith("ar")
    val city = if (isArabic) prayer.cityNameAr else prayer.cityNameEn
    DayloTile(color = DayloSection.Prayer.color, onClick = onOpen) {
        TileTitle(DayloIcons.Prayer, stringResource(Res.string.today_prayer) + " · " + city)
        val next = prayer.next
        if (next != null) {
            val nextName = stringResource(next.prayer.todayLabelRes())
            DayloText(
                text = stringResource(Res.string.today_prayer_next, nextName, dayloTimeText(next.time.hour, next.time.minute)),
                style = Daylo.type.title,
                maxLines = 1,
            )
        }
        DayloText(
            text = stringResource(
                Res.string.today_prayer_progress,
                numbers(prayer.prayedCount.toLong()),
                numbers(prayer.obligatoryCount.toLong()),
            ),
            style = Daylo.type.caption,
        )
    }
}

private fun PrayerName.todayLabelRes() = when (this) {
    PrayerName.Fajr -> Res.string.today_prayer_fajr
    PrayerName.Sunrise -> Res.string.today_prayer_sunrise
    PrayerName.Dhuhr -> Res.string.today_prayer_dhuhr
    PrayerName.Asr -> Res.string.today_prayer_asr
    PrayerName.Maghrib -> Res.string.today_prayer_maghrib
    PrayerName.Isha -> Res.string.today_prayer_isha
}

@Composable
private fun ReadingTile(book: BookNow, busy: Boolean, onIntent: (TodayIntent) -> Unit) {
    val numbers = LocalDayloNumbers.current
    DayloTile(color = DayloSection.Reading.color, onClick = { onIntent(TodayIntent.OpenReading) }) {
        TileTitle(DayloIcons.Book, stringResource(Res.string.today_reading))
        DayloText(book.title, style = Daylo.type.title, maxLines = 2)
        val total = book.totalPages
        val page = if (total == null) {
            stringResource(Res.string.today_reading_page, numbers(book.currentPage.toLong()))
        } else {
            stringResource(Res.string.today_reading_page_of, numbers(book.currentPage.toLong()), numbers(total.toLong()))
        }
        DayloText(listOf(book.author, page).filter { it.isNotEmpty() }.joinToString(" · "), style = Daylo.type.caption, maxLines = 1)
        if (total != null && total > 0) {
            DayloProgressBar(book.currentPage.toFloat() / total, Modifier.padding(top = 10.dp))
        }
        val atEnd = total != null && book.currentPage >= total
        if (!atEnd) {
            val pages = numbers(ReadingDefaults.QUICK_PAGES.toLong())
            val label = stringResource(Res.string.today_reading_more_label, pages, book.title)
            DayloPillButton(
                text = stringResource(Res.string.today_reading_more, pages),
                onClick = { onIntent(TodayIntent.ReadPages(book.bookId)) },
                enabled = !busy,
                color = DayloPalette.White,
                compact = true,
                modifier = Modifier.padding(top = 8.dp).semantics { contentDescription = label },
            )
        }
    }
}

@Composable
private fun MoneyTile(spent: Money, bills: List<BillDue>, paying: Set<Long>, today: LocalDate, onIntent: (TodayIntent) -> Unit) {
    val numbers = LocalDayloNumbers.current
    DayloTile(color = DayloSection.Expenses.color, onClick = { onIntent(TodayIntent.OpenExpenses) }) {
        TileTitle(DayloIcons.Money, stringResource(Res.string.today_money))
        DayloText(moneyText(spent, showPiasters = false), style = Daylo.type.display, maxLines = 1)
        DayloText(stringResource(Res.string.today_bills_soon), style = Daylo.type.label, modifier = Modifier.padding(top = 10.dp))
        if (bills.isEmpty()) {
            DayloText(stringResource(Res.string.today_no_bills_soon))
            return@DayloTile
        }
        bills.take(TodayState.BILLS_SHOWN).forEach { bill ->
            Row(
                Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    DayloText(bill.name, style = Daylo.type.heading, maxLines = 1)
                    DayloText(moneyTextShort(bill.amount) + " · " + dueText(today, bill.dueDate), style = Daylo.type.caption, maxLines = 1)
                }
                val label = stringResource(Res.string.today_mark_paid_label, bill.name)
                DayloPillButton(
                    text = stringResource(Res.string.today_mark_paid),
                    onClick = { onIntent(TodayIntent.PayBill(bill.billId)) },
                    enabled = bill.billId !in paying,
                    compact = true,
                    modifier = Modifier.semantics { contentDescription = label },
                )
            }
        }
        val more = bills.size - TodayState.BILLS_SHOWN
        if (more > 0) {
            DayloPillButton(
                text = pluralStringResource(Res.plurals.today_bills_more, more, numbers(more.toLong())),
                onClick = { onIntent(TodayIntent.OpenBills) },
                color = DayloPalette.White,
                compact = true,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

/** "Due today", "Due in 3 days" or "2 days late". */
@Composable
private fun dueText(today: LocalDate, due: LocalDate): String {
    val numbers = LocalDayloNumbers.current
    val days = today.daysUntil(due)
    return when {
        days < 0 -> pluralStringResource(Res.plurals.today_bill_overdue_days, -days, numbers((-days).toLong()))
        days == 0 -> stringResource(Res.string.today_bill_due_today)
        days == 1 -> stringResource(Res.string.today_bill_due_tomorrow)
        else -> pluralStringResource(Res.plurals.today_bill_due_in_days, days, numbers(days.toLong()))
    }
}

@Composable
private fun MedicineTile(medicine: MedicineDay, onIntent: (TodayIntent) -> Unit) {
    val numbers = LocalDayloNumbers.current
    DayloTile(
        color = DayloSection.Medicine.color,
        onClick = { onIntent(if (medicine.hasMedicines) TodayIntent.OpenMedicine else TodayIntent.AddMedicine) },
    ) {
        TileTitle(DayloIcons.Pill, stringResource(Res.string.today_medicine))
        if (!medicine.hasMedicines) {
            DayloText(stringResource(Res.string.today_medicine_empty))
            DayloPillButton(
                text = stringResource(Res.string.today_add_medicine),
                onClick = { onIntent(TodayIntent.AddMedicine) },
                icon = DayloIcons.Plus,
                compact = true,
                modifier = Modifier.padding(top = 8.dp),
            )
            return@DayloTile
        }
        val doses = medicine.doses
        val taken = doses.count { it.status == DoseStatus.Taken }
        val next = doses.firstOrNull { it.status == DoseStatus.Open }
        when {
            doses.isEmpty() -> DayloText(stringResource(Res.string.today_medicine_none_today), style = Daylo.type.heading)
            else -> DayloText(
                stringResource(Res.string.today_medicine_count, numbers(taken.toLong()), numbers(doses.size.toLong())),
                style = Daylo.type.heading,
            )
        }
        if (doses.isNotEmpty() && next == null) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                DayloIcon(DayloIcons.Check, contentDescription = null, size = 18.dp)
                DayloText(stringResource(Res.string.today_medicine_all_done))
            }
        }
        if (next != null) {
            Row(
                Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DayloText(
                    stringResource(Res.string.today_medicine_next, next.name, dayloTimeText(next.time.hour, next.time.minute)),
                    modifier = Modifier.weight(1f),
                )
                val label = stringResource(Res.string.today_take_label, next.name)
                DayloPillButton(
                    text = stringResource(Res.string.today_take),
                    onClick = { onIntent(TodayIntent.TakeDose(next.medicineId, next.time)) },
                    compact = true,
                    modifier = Modifier.semantics { contentDescription = label },
                )
            }
        }
        if (medicine.refills.isNotEmpty()) {
            val names = medicine.refills.joinToString(stringResource(Res.string.today_separator)) { it.name }
            DayloText(stringResource(Res.string.today_refill, names), style = Daylo.type.caption, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun WaterTile(totalMl: Int, goalMl: Int, onOpen: () -> Unit, onAdd: () -> Unit) {
    val numbers = LocalDayloNumbers.current
    DayloTile(color = DayloSection.Water.color, onClick = onOpen) {
        TileTitle(DayloIcons.Drop, stringResource(Res.string.today_water))
        DayloText(
            stringResource(Res.string.today_water_progress, numbers(totalMl.toLong()), numbers(goalMl.toLong())),
            style = Daylo.type.heading,
        )
        Row(
            Modifier.fillMaxWidth().padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DayloProgressBar(
                progress = if (goalMl <= 0) 0f else (totalMl.toFloat() / goalMl).coerceIn(0f, 1f),
                modifier = Modifier.weight(1f),
            )
            val label = stringResource(Res.string.today_add_water_label, numbers(QUICK_WATER_ML.toLong()))
            DayloPillButton(
                text = stringResource(Res.string.today_add_water, numbers(QUICK_WATER_ML.toLong())),
                onClick = onAdd,
                compact = true,
                modifier = Modifier.semantics { contentDescription = label },
            )
        }
    }
}

@Composable
private fun TileTitle(icon: ImageVector, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        DayloIcon(icon, contentDescription = null, size = 20.dp)
        DayloText(text, style = Daylo.type.label)
    }
}

@Composable
private fun NotificationsOffCard(onTurnOn: () -> Unit) {
    DayloCard {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            DayloIconSquare(DayloIcons.Clock, DayloPalette.Yellow)
            Column(Modifier.weight(1f)) {
                DayloText(stringResource(Res.string.today_notifications_off_title), style = Daylo.type.heading)
                DayloText(stringResource(Res.string.today_notifications_off_body), color = Daylo.colors.textMuted)
            }
        }
        DayloPillButton(
            text = stringResource(Res.string.today_turn_on),
            onClick = onTurnOn,
            color = DayloPalette.Yellow,
            compact = true,
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}

private fun Greeting.text() = when (this) {
    Greeting.Morning -> Res.string.today_greeting_morning
    Greeting.Afternoon -> Res.string.today_greeting_afternoon
    Greeting.Evening -> Res.string.today_greeting_evening
    Greeting.Night -> Res.string.today_greeting_night
}
