package app.daylo.shared.life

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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.common.AppClock
import app.daylo.core.common.today
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloChip
import app.daylo.core.designsystem.component.DayloIcon
import app.daylo.core.designsystem.component.DayloIconButton
import app.daylo.core.designsystem.component.DayloIconSquare
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloScreenHeader
import app.daylo.core.designsystem.component.DayloSectionLabel
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTopBar
import app.daylo.core.designsystem.component.LocalDayloNumbers
import app.daylo.core.designsystem.component.LocalTabBarInset
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.designsystem.theme.accent
import app.daylo.feature.medicine.api.DoseStatus
import app.daylo.feature.medicine.api.MedicineToday
import app.daylo.feature.reading.api.ReadingToday
import app.daylo.feature.rituals.api.RitualsToday
import app.daylo.feature.water.api.WaterToday
import app.daylo.shared.navigation.AppKey
import app.daylo.shared.navigation.AppNavigator
import app.daylo.shared.navigation.AssistantOrigin
import app.daylo.shared.navigation.HealthSegment
import app.daylo.shared.navigation.LibrarySegment
import app.daylo.shared.navigation.LifePillar
import app.daylo.shared.resources.Res
import app.daylo.shared.resources.assistant_open
import app.daylo.shared.resources.health_medicine
import app.daylo.shared.resources.health_water
import app.daylo.shared.resources.health_workout
import app.daylo.shared.resources.library_reading
import app.daylo.shared.resources.life_desc_focus
import app.daylo.shared.resources.life_desc_medicine
import app.daylo.shared.resources.life_desc_notes
import app.daylo.shared.resources.life_desc_reading
import app.daylo.shared.resources.life_desc_water
import app.daylo.shared.resources.life_desc_workout
import app.daylo.shared.resources.life_group_body
import app.daylo.shared.resources.life_group_mind
import app.daylo.shared.resources.life_hub_subtitle
import app.daylo.shared.resources.life_status_done
import app.daylo.shared.resources.life_status_focus_min
import app.daylo.shared.resources.life_status_ratio
import app.daylo.shared.resources.life_status_reading_now
import app.daylo.shared.resources.life_status_tasks
import app.daylo.shared.resources.life_status_water
import app.daylo.shared.resources.life_tool_focus
import app.daylo.shared.resources.life_tool_notes
import app.daylo.shared.resources.tab_life
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/**
 * Unified Life Hub Dashboard showing all Body & Health and Mind & Routine tools as clear,
 * scannable cards with live daily status badges. Tapping a card pushes its dedicated screen.
 */
@Composable
internal fun LifeHub(
    navigator: AppNavigator,
    clock: AppClock = koinInject(),
    medicineToday: MedicineToday = koinInject(),
    waterToday: WaterToday = koinInject(),
    ritualsToday: RitualsToday = koinInject(),
    readingToday: ReadingToday = koinInject(),
) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val numbers = LocalDayloNumbers.current
    val today = remember(clock) { clock.today() }

    val medicineFlow = remember(medicineToday, today) { medicineToday.observeDay(today) }
    val waterFlow = remember(waterToday, today) { waterToday.observeDay(today) }
    val tasksFlow = remember(ritualsToday, today) { ritualsToday.observeTasks(today) }
    val focusFlow = remember(ritualsToday, today) { ritualsToday.observeFocusMinutesBetween(today, today) }
    val readingFlow = remember(readingToday) { readingToday.observeReadingNow() }

    val medicineDay by medicineFlow.collectAsStateWithLifecycle(initialValue = null)
    val waterDay by waterFlow.collectAsStateWithLifecycle(initialValue = null)
    val tasks by tasksFlow.collectAsStateWithLifecycle(initialValue = null)
    val focusMinutes by focusFlow.collectAsStateWithLifecycle(initialValue = null)
    val bookNow by readingFlow.collectAsStateWithLifecycle(initialValue = null)

    val medicineStatus = medicineDay?.doses?.takeIf { it.isNotEmpty() }?.let { doses ->
        if (doses.all { it.status != DoseStatus.Open }) {
            stringResource(Res.string.life_status_done)
        } else {
            val taken = doses.count { it.status == DoseStatus.Taken }
            stringResource(
                Res.string.life_status_ratio,
                numbers(taken.toLong()),
                numbers(doses.size.toLong()),
            )
        }
    }

    val waterStatus = waterDay?.let { day ->
        stringResource(
            Res.string.life_status_water,
            numbers(day.totalMl.toLong()),
            numbers(day.goalMl.toLong()),
        )
    }

    val focusStatus = when {
        !tasks.isNullOrEmpty() -> {
            val list = tasks.orEmpty()
            val done = list.count { it.done }
            stringResource(
                Res.string.life_status_tasks,
                numbers(done.toLong()),
                numbers(list.size.toLong()),
            )
        }
        (focusMinutes ?: 0) > 0 -> stringResource(
            Res.string.life_status_focus_min,
            numbers((focusMinutes ?: 0).toLong()),
        )
        else -> null
    }

    val readingStatus = bookNow?.let { book ->
        val total = book.totalPages
        if (total != null && total > 0) {
            stringResource(
                Res.string.life_status_ratio,
                numbers(book.currentPage.toLong()),
                numbers(total.toLong()),
            )
        } else {
            stringResource(Res.string.life_status_reading_now)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = top + 8.dp,
            bottom = LocalTabBarInset.current + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                DayloScreenHeader(
                    title = stringResource(Res.string.tab_life),
                    trailing = {
                        DayloIconButton(
                            icon = DayloIcons.Sparkle,
                            contentDescription = stringResource(Res.string.assistant_open),
                            onClick = { navigator.navigate(AppKey.Assistant(AssistantOrigin.Today)) },
                        )
                    },
                )
                DayloText(
                    text = stringResource(Res.string.life_hub_subtitle),
                    style = Daylo.type.body,
                    color = Daylo.colors.textMuted,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
        }

        item { DayloSectionLabel(stringResource(Res.string.life_group_body)) }
        item {
            LifeToolCard(
                title = stringResource(Res.string.health_medicine),
                description = stringResource(Res.string.life_desc_medicine),
                icon = DayloIcons.Pill,
                accent = DayloSection.Medicine.accent(),
                status = medicineStatus,
                onClick = {
                    navigator.lifePillar = LifePillar.Body
                    navigator.healthSegment = HealthSegment.Medicine
                    navigator.navigate(AppKey.LifeMedicine)
                },
            )
        }
        item {
            LifeToolCard(
                title = stringResource(Res.string.health_water),
                description = stringResource(Res.string.life_desc_water),
                icon = DayloIcons.Drop,
                accent = DayloSection.Water.accent(),
                status = waterStatus,
                onClick = {
                    navigator.lifePillar = LifePillar.Body
                    navigator.healthSegment = HealthSegment.Water
                    navigator.navigate(AppKey.LifeWater)
                },
            )
        }
        item {
            LifeToolCard(
                title = stringResource(Res.string.health_workout),
                description = stringResource(Res.string.life_desc_workout),
                icon = DayloIcons.Lift,
                accent = DayloSection.Workout.accent(),
                status = null,
                onClick = {
                    navigator.lifePillar = LifePillar.Body
                    navigator.healthSegment = HealthSegment.Workout
                    navigator.navigate(AppKey.LifeWorkout)
                },
            )
        }

        item { DayloSectionLabel(stringResource(Res.string.life_group_mind)) }
        item {
            LifeToolCard(
                title = stringResource(Res.string.life_tool_focus),
                description = stringResource(Res.string.life_desc_focus),
                icon = DayloIcons.Clock,
                accent = Daylo.colors.iris,
                status = focusStatus,
                onClick = {
                    navigator.lifePillar = LifePillar.Mind
                    navigator.librarySegment = LibrarySegment.Focus
                    navigator.navigate(AppKey.LifeFocus)
                },
            )
        }
        item {
            LifeToolCard(
                title = stringResource(Res.string.library_reading),
                description = stringResource(Res.string.life_desc_reading),
                icon = DayloIcons.Book,
                accent = DayloSection.Reading.accent(),
                status = readingStatus,
                onClick = {
                    navigator.lifePillar = LifePillar.Mind
                    navigator.librarySegment = LibrarySegment.Reading
                    navigator.navigate(AppKey.LifeReading)
                },
            )
        }
        item {
            LifeToolCard(
                title = stringResource(Res.string.life_tool_notes),
                description = stringResource(Res.string.life_desc_notes),
                icon = DayloIcons.Note,
                accent = DayloSection.Notes.accent(),
                status = null,
                onClick = {
                    navigator.lifePillar = LifePillar.Mind
                    navigator.librarySegment = LibrarySegment.Notes
                    navigator.navigate(AppKey.LifeNotes)
                },
            )
        }
    }
}

@Composable
private fun LifeToolCard(
    title: String,
    description: String,
    icon: ImageVector,
    accent: Color,
    status: String?,
    onClick: () -> Unit,
) {
    DayloCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        onClickLabel = title,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DayloIconSquare(icon = icon, color = accent, size = 46.dp, iconSize = 22.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DayloText(
                        text = title,
                        style = Daylo.type.heading,
                        maxLines = 1,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (status != null) {
                        DayloChip(text = status, color = accent)
                    }
                }
                DayloText(
                    text = description,
                    style = Daylo.type.caption,
                    color = Daylo.colors.textMuted,
                    maxLines = 2,
                )
            }
            DayloIcon(
                icon = DayloIcons.Chevron,
                contentDescription = null,
                tint = Daylo.colors.textMuted,
                size = 20.dp,
            )
        }
    }
}

/** Shared top bar for Life tool screens pushed from [LifeHub]. */
@Composable
internal fun LifeFeatureHeader(
    title: String,
    onBack: () -> Unit,
    onOpenAssistant: () -> Unit,
) {
    DayloTopBar(
        title = title,
        onBack = onBack,
        trailing = {
            DayloIconButton(
                icon = DayloIcons.Sparkle,
                contentDescription = stringResource(Res.string.assistant_open),
                onClick = onOpenAssistant,
            )
        },
    )
}
