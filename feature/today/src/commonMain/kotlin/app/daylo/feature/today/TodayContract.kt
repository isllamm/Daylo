package app.daylo.feature.today

import app.daylo.feature.medicine.api.MedicineDay
import app.daylo.feature.water.api.WaterDay
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

data class TodayState(
    val greeting: Greeting = Greeting.Morning,
    val date: LocalDate? = null,
    val medicine: MedicineDay? = null,
    val water: WaterDay? = null,
    val notificationsOff: Boolean = false,
)

enum class Greeting {
    Morning, Afternoon, Evening, Night;

    companion object {
        fun forHour(hour: Int): Greeting = when (hour) {
            in 5..11 -> Morning
            in 12..16 -> Afternoon
            in 17..21 -> Evening
            else -> Night
        }
    }
}

sealed interface TodayIntent {
    /** Read the clock again (on start and when the screen comes back). */
    data object Refresh : TodayIntent
    data object OpenSettings : TodayIntent
    data object OpenMedicine : TodayIntent
    data object AddMedicine : TodayIntent
    data class TakeDose(val medicineId: Long, val time: LocalTime) : TodayIntent
    data object OpenWater : TodayIntent
    data class AddWater(val amountMl: Int) : TodayIntent
    data object TurnOnNotifications : TodayIntent
}

sealed interface TodayEffect {
    data object OpenSettings : TodayEffect
    data object OpenMedicine : TodayEffect
    data object AddMedicine : TodayEffect
    data object OpenWater : TodayEffect
    data class DoseTaken(val name: String) : TodayEffect
    data class WaterAdded(val amountMl: Int) : TodayEffect
}
