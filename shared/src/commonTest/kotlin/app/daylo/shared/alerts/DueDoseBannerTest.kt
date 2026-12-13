package app.daylo.shared.alerts

import app.daylo.feature.medicine.api.DoseStatus
import app.daylo.feature.medicine.api.MedicineDay
import app.daylo.feature.medicine.api.PlannedDose
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

class DueDoseBannerTest {
    private val date = LocalDate(2026, 12, 13)

    private fun dose(
        id: Long,
        name: String,
        hour: Int,
        minute: Int = 0,
        status: DoseStatus = DoseStatus.Open,
        strongAlert: Boolean = false,
    ) = PlannedDose(
        medicineId = id,
        name = name,
        dose = "1 pill",
        time = LocalTime(hour, minute),
        status = status,
        strongAlert = strongAlert,
    )

    @Test
    fun ignoresFutureTakenAndSkippedDoses() {
        val day = MedicineDay(
            date = date,
            hasMedicines = true,
            doses = listOf(
                dose(1, "Morning", hour = 8, status = DoseStatus.Taken),
                dose(2, "Noon", hour = 12, status = DoseStatus.Skipped),
                dose(3, "Evening", hour = 20, status = DoseStatus.Open),
            ),
            refills = emptyList(),
        )
        assertNull(pickDueDose(day, LocalTime(14, 0), emptySet()))
    }

    @Test
    fun prioritizesStrongAlertOverEarlierNormalDueDose() {
        val regularEarly = dose(1, "Vitamin D", hour = 8, strongAlert = false)
        val strongLater = dose(2, "Heart Pill", hour = 9, strongAlert = true)
        val day = MedicineDay(
            date = date,
            hasMedicines = true,
            doses = listOf(regularEarly, strongLater),
            refills = emptyList(),
        )
        assertEquals(strongLater, pickDueDose(day, LocalTime(10, 0), emptySet()))
    }

    @Test
    fun picksEarliestDueDoseOnSamePriorityAndRespectsDismissedKeys() {
        val earlier = dose(1, "Iron", hour = 8, strongAlert = false)
        val later = dose(2, "Zinc", hour = 10, strongAlert = false)
        val day = MedicineDay(
            date = date,
            hasMedicines = true,
            doses = listOf(later, earlier),
            refills = emptyList(),
        )
        assertEquals(earlier, pickDueDose(day, LocalTime(11, 0), emptySet()))

        val dismissed = setOf(dueDoseKey(date, earlier))
        assertEquals(later, pickDueDose(day, LocalTime(11, 0), dismissed))
    }
}
