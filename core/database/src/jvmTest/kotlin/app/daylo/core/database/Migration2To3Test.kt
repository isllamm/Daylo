package app.daylo.core.database

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import app.daylo.core.database.bill.BillEntity
import app.daylo.core.database.expense.ExpenseEntity
import app.daylo.core.database.savings.SavingsEntryEntity
import app.daylo.core.database.savings.SavingsGoalEntity
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

/** A phone with the phase 2 database (version 2) must keep its data when the app updates to version 3. */
class Migration2To3Test {
    @Test
    fun version2UpgradesToVersion3WithoutLosingData() = runTest {
        val file = File.createTempFile("daylo-migration", ".db").apply { delete(); deleteOnExit() }

        // Version 2, exactly as written in schemas/.../2.json, with some phase 2 data in it.
        BundledSQLiteDriver().open(file.absolutePath).apply {
            listOf(
                "CREATE TABLE IF NOT EXISTS `category` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `key` TEXT, `name` TEXT NOT NULL, `icon` TEXT NOT NULL, `colorArgb` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL)",
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_category_key` ON `category` (`key`)",
                "CREATE TABLE IF NOT EXISTS `medicine` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `dose` TEXT NOT NULL, `perDose` INTEGER NOT NULL, `stockCount` INTEGER, `refillAt` INTEGER NOT NULL, `startDate` INTEGER NOT NULL, `endDate` INTEGER, `active` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)",
                "CREATE TABLE IF NOT EXISTS `medicine_schedule` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `medicineId` INTEGER NOT NULL, `minuteOfDay` INTEGER NOT NULL, `days` INTEGER NOT NULL, FOREIGN KEY(`medicineId`) REFERENCES `medicine`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                "CREATE INDEX IF NOT EXISTS `index_medicine_schedule_medicineId` ON `medicine_schedule` (`medicineId`)",
                "CREATE TABLE IF NOT EXISTS `dose_log` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `medicineId` INTEGER NOT NULL, `scheduledDate` INTEGER NOT NULL, `scheduledMinute` INTEGER NOT NULL, `status` TEXT NOT NULL, `actedAt` INTEGER NOT NULL, FOREIGN KEY(`medicineId`) REFERENCES `medicine`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_dose_log_medicineId_scheduledDate_scheduledMinute` ON `dose_log` (`medicineId`, `scheduledDate`, `scheduledMinute`)",
                "CREATE INDEX IF NOT EXISTS `index_dose_log_scheduledDate` ON `dose_log` (`scheduledDate`)",
                "CREATE TABLE IF NOT EXISTS `water_entry` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `amountMl` INTEGER NOT NULL, `at` INTEGER NOT NULL)",
                "CREATE INDEX IF NOT EXISTS `index_water_entry_at` ON `water_entry` (`at`)",
                "CREATE TABLE IF NOT EXISTS `reminder_snooze` (`occurrenceKey` TEXT NOT NULL, `ruleKey` TEXT NOT NULL, `occurrence` TEXT NOT NULL, `until` INTEGER NOT NULL, PRIMARY KEY(`occurrenceKey`))",
            ).forEach { execSQL(it) }
            execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
            execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '14c775cdf765b731fe199c8e06e4554f')")
            execSQL("INSERT INTO category (`key`, name, icon, colorArgb, sortOrder) VALUES ('food', 'Food', 'food', 4294937119, 0)")
            execSQL("INSERT INTO water_entry (amountMl, at) VALUES (250, 1000)")
            execSQL("PRAGMA user_version = 2")
            close()
        }

        val database = Room.databaseBuilder<AppDatabase>(name = file.absolutePath).buildDayloDatabase(Dispatchers.IO)
        try {
            assertEquals(listOf("food"), database.categoryDao().observeAll().first().map { it.key })
            assertEquals(listOf(250), database.backupDao().waterEntries().map { it.amountMl })

            // The new money tables work.
            val billId = database.billDao().insert(
                BillEntity(
                    name = "Internet", amountPiasters = 45_000, kind = "bill", cycle = "monthly", everyDays = 30, anchorDay = 15,
                    nextDue = 20_437, remindDaysBefore = 1, remindMinute = 540, active = true, createdAt = 1,
                ),
            )
            database.expenseDao().insert(
                ExpenseEntity(amountPiasters = 45_000, categoryId = 1, note = "Internet", date = 20_420, billId = billId, createdAt = 2),
            )
            val goalId = database.savingsDao().insertGoal(SavingsGoalEntity(name = "Laptop", targetPiasters = 6_000_000, deadline = null, createdAt = 3))
            database.savingsDao().insertEntry(SavingsEntryEntity(goalId = goalId, amountPiasters = 50_000, at = 4, note = ""))
            assertEquals(45_000L, database.expenseDao().observeTotalBetween(20_400, 20_430).first())
            assertEquals(50_000L, database.savingsDao().total(goalId))
        } finally {
            database.close()
            file.delete()
        }
    }
}
