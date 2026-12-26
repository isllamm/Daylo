package app.daylo.shared.life

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.daylo.core.designsystem.component.DayloIconButton
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloRailItem
import app.daylo.core.designsystem.component.DayloScreenHeader
import app.daylo.core.designsystem.component.DayloSectionRail
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.designsystem.theme.accent
import app.daylo.feature.medicine.presentation.MedicineRoute
import app.daylo.feature.notes.presentation.NotesRoute
import app.daylo.feature.reading.presentation.ReadingRoute
import app.daylo.feature.rituals.presentation.RitualsRoute
import app.daylo.feature.water.presentation.WaterRoute
import app.daylo.feature.workout.presentation.WorkoutRoute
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
import app.daylo.shared.resources.library_focus
import app.daylo.shared.resources.library_notes
import app.daylo.shared.resources.library_reading
import app.daylo.shared.resources.life_overline_body
import app.daylo.shared.resources.life_overline_mind
import org.jetbrains.compose.resources.stringResource

private enum class LifeSection {
    Medicine,
    Water,
    Workout,
    Focus,
    Reading,
    Notes,
}

/**
 * Unified Life tab with a single-row Glint icon+label rail combining Body and Mind destinations.
 * Keeps `AppNavigator`'s pillar/segment fields in sync for deep links and saved state.
 */
@Composable
internal fun LifeHub(navigator: AppNavigator) {
    val active = when (navigator.lifePillar) {
        LifePillar.Body -> when (navigator.healthSegment) {
            HealthSegment.Medicine -> LifeSection.Medicine
            HealthSegment.Water -> LifeSection.Water
            HealthSegment.Workout -> LifeSection.Workout
        }
        LifePillar.Mind -> when (navigator.librarySegment) {
            LibrarySegment.Focus -> LifeSection.Focus
            LibrarySegment.Reading -> LifeSection.Reading
            LibrarySegment.Notes -> LifeSection.Notes
        }
    }
    val dir = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1
    val items = listOf(
        DayloRailItem(LifeSection.Medicine, stringResource(Res.string.health_medicine), DayloIcons.Pill, DayloSection.Medicine.accent()),
        DayloRailItem(LifeSection.Water, stringResource(Res.string.health_water), DayloIcons.Drop, DayloSection.Water.accent()),
        DayloRailItem(LifeSection.Workout, stringResource(Res.string.health_workout), DayloIcons.Lift, DayloSection.Workout.accent()),
        DayloRailItem(LifeSection.Focus, stringResource(Res.string.library_focus), DayloIcons.Clock, Daylo.colors.iris),
        DayloRailItem(LifeSection.Reading, stringResource(Res.string.library_reading), DayloIcons.Book, DayloSection.Reading.accent()),
        DayloRailItem(LifeSection.Notes, stringResource(Res.string.library_notes), DayloIcons.Note, DayloSection.Notes.accent()),
    )

    val onSelect: (LifeSection) -> Unit = { section ->
        when (section) {
            LifeSection.Medicine -> {
                navigator.lifePillar = LifePillar.Body
                navigator.healthSegment = HealthSegment.Medicine
            }
            LifeSection.Water -> {
                navigator.lifePillar = LifePillar.Body
                navigator.healthSegment = HealthSegment.Water
            }
            LifeSection.Workout -> {
                navigator.lifePillar = LifePillar.Body
                navigator.healthSegment = HealthSegment.Workout
            }
            LifeSection.Focus -> {
                navigator.lifePillar = LifePillar.Mind
                navigator.librarySegment = LibrarySegment.Focus
            }
            LifeSection.Reading -> {
                navigator.lifePillar = LifePillar.Mind
                navigator.librarySegment = LibrarySegment.Reading
            }
            LifeSection.Notes -> {
                navigator.lifePillar = LifePillar.Mind
                navigator.librarySegment = LibrarySegment.Notes
            }
        }
    }

    val header: @Composable () -> Unit = {
        val overline = when (active) {
            LifeSection.Medicine, LifeSection.Water, LifeSection.Workout -> stringResource(Res.string.life_overline_body)
            LifeSection.Focus, LifeSection.Reading, LifeSection.Notes -> stringResource(Res.string.life_overline_mind)
        }
        val title = items.first { it.value == active }.label
        val origin = when (active) {
            LifeSection.Medicine -> AssistantOrigin.Medicine
            LifeSection.Water -> AssistantOrigin.Water
            LifeSection.Workout -> AssistantOrigin.Workout
            LifeSection.Focus -> AssistantOrigin.Today
            LifeSection.Reading -> AssistantOrigin.Reading
            LifeSection.Notes -> AssistantOrigin.Notes
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DayloScreenHeader(
                title = title,
                overline = overline,
                trailing = {
                    DayloIconButton(
                        icon = DayloIcons.Sparkle,
                        contentDescription = stringResource(Res.string.assistant_open),
                        onClick = { navigator.navigate(AppKey.Assistant(origin)) },
                    )
                },
            )
            DayloSectionRail(
                items = items,
                selected = active,
                onSelect = onSelect,
            )
        }
    }

    AnimatedContent(
        targetState = active,
        transitionSpec = {
            val forward = targetState.ordinal >= initialState.ordinal
            val sign = if (forward) dir else -dir
            (slideInHorizontally(tween(220)) { sign * it / 10 } + fadeIn(tween(200))) togetherWith
                (slideOutHorizontally(tween(180)) { -sign * it / 12 } + fadeOut(tween(150)))
        },
        label = "life-section",
    ) { section ->
        when (section) {
            LifeSection.Medicine -> MedicineRoute(
                header = header,
                onOpenMedicine = { navigator.navigate(AppKey.MedicineDetail(it)) },
                onAddMedicine = { navigator.navigate(AppKey.MedicineEdit(null)) },
            )
            LifeSection.Water -> WaterRoute(
                header = header,
                onOpenSettings = { navigator.navigate(AppKey.WaterSettings) },
            )
            LifeSection.Workout -> WorkoutRoute(
                header = header,
                onOpenLog = { navigator.navigate(AppKey.WorkoutLog(it)) },
                onOpenHistory = { navigator.navigate(AppKey.WorkoutDetail(it)) },
                onAddExercise = { navigator.navigate(AppKey.ExerciseEdit(null)) },
                onOpenExercise = { navigator.navigate(AppKey.ExerciseEdit(it)) },
            )
            LifeSection.Focus -> RitualsRoute(header = header)
            LifeSection.Reading -> ReadingRoute(
                header = header,
                onAddBook = { navigator.navigate(AppKey.BookEdit(null)) },
                onOpenBook = { navigator.navigate(AppKey.BookEdit(it)) },
            )
            LifeSection.Notes -> NotesRoute(
                header = header,
                onAdd = { link -> navigator.navigate(AppKey.NoteEdit(null, startAsLink = link)) },
                onOpenNote = { navigator.navigate(AppKey.NoteEdit(it)) },
            )
        }
    }
}
