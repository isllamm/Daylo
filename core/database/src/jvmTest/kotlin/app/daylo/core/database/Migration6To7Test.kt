package app.daylo.core.database

import androidx.room3.Room
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest

/** A phone with the phase 6 database (version 6) keeps its medicines and gains the strong-alert column. */
class Migration6To7Test {
    @Test
    fun version6UpgradesToVersion7WithoutLosingData() = runTest {
        val file = File.createTempFile("daylo-migration", ".db").apply { delete(); deleteOnExit() }
        createDatabaseFromSchema(
            file,
            version = 6,
            fill = listOf(
                "INSERT INTO medicine (name, dose, perDose, stockCount, refillAt, startDate, endDate, active, createdAt) " +
                    "VALUES ('Vitamin D', '1 tablet', 1, 30, 5, 20430, NULL, 1, 1)",
            ),
        )

        val database = Room.databaseBuilder<AppDatabase>(name = file.absolutePath).buildDayloDatabase(Dispatchers.IO)
        try {
            val dao = database.medicineDao()
            val old = dao.active().single()
            assertEquals("Vitamin D", old.name)
            assertFalse(old.strongAlert)

            dao.update(old.copy(strongAlert = true))
            assertTrue(dao.medicine(old.id)?.strongAlert == true)
        } finally {
            database.close()
            file.delete()
        }
    }
}
