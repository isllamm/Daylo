package app.daylo.core.database

import androidx.room3.Room
import app.daylo.core.database.prayer.PrayerLogEntity
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest

/** A phone with the version 7 database keeps its medicines and gains the prayer_log table. */
class Migration7To8Test {
    @Test
    fun version7UpgradesToVersion8WithoutLosingData() = runTest {
        val file = File.createTempFile("daylo-migration-7-8", ".db").apply { delete(); deleteOnExit() }
        createDatabaseFromSchema(
            file,
            version = 7,
            fill = listOf(
                "INSERT INTO medicine (name, dose, perDose, stockCount, refillAt, startDate, endDate, active, createdAt, strongAlert) " +
                    "VALUES ('Vitamin D', '1 tablet', 1, 30, 5, 20430, NULL, 1, 1, 1)",
            ),
        )

        val database = Room.databaseBuilder<AppDatabase>(name = file.absolutePath).buildDayloDatabase(Dispatchers.IO)
        try {
            val med = database.medicineDao().active().single()
            assertEquals("Vitamin D", med.name)

            val prayerDao = database.prayerLogDao()
            prayerDao.insertIgnore(PrayerLogEntity(date = 20_435, prayer = "Fajr", prayedAt = 123456L))
            val saved = prayerDao.forDate(20_435).single()
            assertEquals("Fajr", saved.prayer)
            assertEquals(123456L, saved.prayedAt)
        } finally {
            database.close()
            file.delete()
        }
    }
}
