package app.daylo.shared.health

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import app.daylo.core.designsystem.component.DayloScreenHeader
import app.daylo.core.designsystem.component.DayloSegments
import app.daylo.feature.medicine.impl.presentation.MedicineRoute
import app.daylo.feature.water.impl.presentation.WaterRoute
import app.daylo.feature.workout.presentation.WorkoutRoute
import app.daylo.shared.navigation.AppKey
import app.daylo.shared.navigation.AppNavigator
import app.daylo.shared.navigation.HealthSegment
import app.daylo.shared.resources.Res
import app.daylo.shared.resources.health_medicine
import app.daylo.shared.resources.health_water
import app.daylo.shared.resources.health_workout
import app.daylo.shared.resources.tab_health
import org.jetbrains.compose.resources.stringResource

/** The Health tab: Medicine, Water or Workout, picked at the top. */
@Composable
internal fun HealthHub(navigator: AppNavigator) {
    val header: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DayloScreenHeader(stringResource(Res.string.tab_health))
            DayloSegments(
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
        }
    }
    when (navigator.healthSegment) {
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
}
