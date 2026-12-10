package app.daylo.core.database

import androidx.room3.Room
import app.daylo.core.database.medicine.DoseLogEntity
import app.daylo.core.database.medicine.MedicineEntity
import app.daylo.core.database.medicine.MedicineScheduleEntity
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest

class MedicineDaoTest {
    private val database = Room.inMemoryDatabaseBuilder<AppDatabase>().buildDayloDatabase(Dispatchers.IO)
    private val medicines = database.medicineDao()
    private val doses = database.doseLogDao()

    @AfterTest
    fun close() = database.close()

    private fun medicine(stock: Int?) = MedicineEntity(
        name = "Vitamin D", dose = "1 tablet", perDose = 1, stockCount = stock, refillAt = 10,
        startDate = 20_000, endDate = null, active = true, createdAt = 0,
    )

    @Test
    fun stockGoesDownButNeverBelowZero() = runTest {
        val id = medicines.insert(medicine(stock = 2))
        medicines.changeStock(id, -1)
        assertEquals(1, medicines.medicine(id)?.stockCount)
        medicines.changeStock(id, -5)
        assertEquals(0, medicines.medicine(id)?.stockCount)
    }

    @Test
    fun untrackedStockStaysUntracked() = runTest {
        val id = medicines.insert(medicine(stock = null))
        medicines.changeStock(id, -1)
        assertNull(medicines.medicine(id)?.stockCount)
    }

    @Test
    fun oneLogPerDoseAndDeletingTheMedicineRemovesItsData() = runTest {
        val id = medicines.insert(medicine(stock = 5))
        medicines.insertSchedules(listOf(MedicineScheduleEntity(medicineId = id, minuteOfDay = 480, days = 127)))
        doses.put(DoseLogEntity(medicineId = id, scheduledDate = 20_001, scheduledMinute = 480, status = "taken", actedAt = 1))
        // The same dose again replaces the first answer instead of adding a second row.
        doses.put(DoseLogEntity(medicineId = id, scheduledDate = 20_001, scheduledMinute = 480, status = "skipped", actedAt = 2))
        assertEquals(listOf("skipped"), doses.since(20_000).map { it.status })

        medicines.delete(id)
        assertEquals(emptyList(), medicines.schedules())
        assertEquals(emptyList(), doses.since(0))
    }
}
