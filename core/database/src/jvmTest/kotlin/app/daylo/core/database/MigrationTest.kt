package app.daylo.core.database

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import app.daylo.core.database.medicine.MedicineEntity
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

/** A phone with the phase 1 database (version 1) must keep its data when the app updates to version 2. */
class MigrationTest {
    @Test
    fun version1UpgradesToVersion2WithoutLosingData() = runTest {
        val file = File.createTempFile("daylo-migration", ".db").apply { delete(); deleteOnExit() }

        // Version 1, exactly as written in schemas/.../1.json, with one category in it.
        BundledSQLiteDriver().open(file.absolutePath).apply {
            execSQL("CREATE TABLE IF NOT EXISTS `category` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `key` TEXT, `name` TEXT NOT NULL, `icon` TEXT NOT NULL, `colorArgb` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL)")
            execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_category_key` ON `category` (`key`)")
            execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
            execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '04e5d130330107e67d9eb7ce41f1ca24')")
            execSQL("INSERT INTO category (`key`, name, icon, colorArgb, sortOrder) VALUES ('food', 'Food', 'food', 4294937119, 1)")
            execSQL("PRAGMA user_version = 1")
            close()
        }

        val database = Room.databaseBuilder<AppDatabase>(name = file.absolutePath).buildDayloDatabase(Dispatchers.IO)
        try {
            assertEquals(listOf("food"), database.categoryDao().observeAll().first().map { it.key })
            val id = database.medicineDao().insert(
                MedicineEntity(
                    name = "Omega-3", dose = "1 capsule", perDose = 1, stockCount = 6, refillAt = 10,
                    startDate = 20_000, endDate = null, active = true, createdAt = 0,
                ),
            )
            assertEquals("Omega-3", database.medicineDao().medicine(id)?.name)
        } finally {
            database.close()
            file.delete()
        }
    }
}
