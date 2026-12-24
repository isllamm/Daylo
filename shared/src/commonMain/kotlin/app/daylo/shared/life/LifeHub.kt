package app.daylo.shared.life

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import app.daylo.core.designsystem.component.DayloIconButton
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloScreenHeader
import app.daylo.core.designsystem.component.DayloSegments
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
import app.daylo.shared.resources.life_body
import app.daylo.shared.resources.life_mind
import app.daylo.shared.resources.tab_life
import org.jetbrains.compose.resources.stringResource

/**
 * Unified Life tab combining Body (Medicine, Water, Workout) and Mind (Reading, Notes & Links).
 */
@Composable
internal fun LifeHub(navigator: AppNavigator) {
    val header: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DayloScreenHeader(
                title = stringResource(Res.string.tab_life),
                trailing = {
                    val origin = when (navigator.lifePillar) {
                        LifePillar.Body -> when (navigator.healthSegment) {
                            HealthSegment.Medicine -> AssistantOrigin.Medicine
                            HealthSegment.Water -> AssistantOrigin.Water
                            HealthSegment.Workout -> AssistantOrigin.Workout
                        }
                        LifePillar.Mind -> when (navigator.librarySegment) {
                            LibrarySegment.Focus -> AssistantOrigin.Today
                            LibrarySegment.Reading -> AssistantOrigin.Reading
                            LibrarySegment.Notes -> AssistantOrigin.Notes
                        }
                    }
                    DayloIconButton(
                        icon = DayloIcons.Sparkle,
                        contentDescription = stringResource(Res.string.assistant_open),
                        onClick = { navigator.navigate(AppKey.Assistant(origin)) },
                    )
                },
            )
            DayloSegments(
                options = LifePillar.entries,
                selected = navigator.lifePillar,
                onSelect = { navigator.lifePillar = it },
                label = { pillar ->
                    stringResource(
                        when (pillar) {
                            LifePillar.Body -> Res.string.life_body
                            LifePillar.Mind -> Res.string.life_mind
                        },
                    )
                },
            )
            when (navigator.lifePillar) {
                LifePillar.Body -> DayloSegments(
                    options = HealthSegment.entries,
                    selected = navigator.healthSegment,
                    onSelect = { navigator.healthSegment = it },
                    label = { segment ->
                        stringResource(
                            when (segment) {
                                HealthSegment.Medicine -> Res.string.health_medicine
                                HealthSegment.Water -> Res.string.health_water
                                HealthSegment.Workout -> Res.string.health_workout
                            },
                        )
                    },
                )
                LifePillar.Mind -> DayloSegments(
                    options = LibrarySegment.entries,
                    selected = navigator.librarySegment,
                    onSelect = { navigator.librarySegment = it },
                    label = { segment ->
                        stringResource(
                            when (segment) {
                                LibrarySegment.Focus -> Res.string.library_focus
                                LibrarySegment.Reading -> Res.string.library_reading
                                LibrarySegment.Notes -> Res.string.library_notes
                            },
                        )
                    },
                )
            }
        }
    }

    when (navigator.lifePillar) {
        LifePillar.Body -> when (navigator.healthSegment) {
            HealthSegment.Medicine -> MedicineRoute(
                header = header,
                onOpenMedicine = { navigator.navigate(AppKey.MedicineDetail(it)) },
                onAddMedicine = { navigator.navigate(AppKey.MedicineEdit(null)) },
            )
            HealthSegment.Water -> WaterRoute(
                header = header,
                onOpenSettings = { navigator.navigate(AppKey.WaterSettings) },
            )
            HealthSegment.Workout -> WorkoutRoute(
                header = header,
                onOpenLog = { navigator.navigate(AppKey.WorkoutLog(it)) },
                onOpenHistory = { navigator.navigate(AppKey.WorkoutDetail(it)) },
                onAddExercise = { navigator.navigate(AppKey.ExerciseEdit(null)) },
                onOpenExercise = { navigator.navigate(AppKey.ExerciseEdit(it)) },
            )
        }
        LifePillar.Mind -> when (navigator.librarySegment) {
            LibrarySegment.Focus -> RitualsRoute(header = header)
            LibrarySegment.Reading -> ReadingRoute(
                header = header,
                onAddBook = { navigator.navigate(AppKey.BookEdit(null)) },
                onOpenBook = { navigator.navigate(AppKey.BookEdit(it)) },
            )
            LibrarySegment.Notes -> NotesRoute(
                header = header,
                onAdd = { link -> navigator.navigate(AppKey.NoteEdit(null, startAsLink = link)) },
                onOpenNote = { navigator.navigate(AppKey.NoteEdit(it)) },
            )
        }
    }
}
