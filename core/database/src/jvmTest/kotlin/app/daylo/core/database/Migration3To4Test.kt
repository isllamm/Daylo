package app.daylo.core.database

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import app.daylo.core.database.book.BookEntity
import app.daylo.core.database.note.NoteEntity
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

/** A phone with the phase 3 database (version 3) must keep its data when the app updates to version 4. */
class Migration3To4Test {
    @Test
    fun version3UpgradesToVersion4WithoutLosingData() = runTest {
        val file = File.createTempFile("daylo-migration", ".db").apply { delete(); deleteOnExit() }

        // Version 3, exactly as written in schemas/.../3.json, with some phase 3 data in it.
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
                "CREATE TABLE IF NOT EXISTS `expense` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `amountPiasters` INTEGER NOT NULL, `categoryId` INTEGER, `note` TEXT NOT NULL, `date` INTEGER NOT NULL, `billId` INTEGER, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`categoryId`) REFERENCES `category`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL , FOREIGN KEY(`billId`) REFERENCES `bill`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )",
                "CREATE INDEX IF NOT EXISTS `index_expense_date` ON `expense` (`date`)",
                "CREATE INDEX IF NOT EXISTS `index_expense_categoryId` ON `expense` (`categoryId`)",
                "CREATE INDEX IF NOT EXISTS `index_expense_billId` ON `expense` (`billId`)",
                "CREATE TABLE IF NOT EXISTS `bill` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `amountPiasters` INTEGER NOT NULL, `kind` TEXT NOT NULL, `cycle` TEXT NOT NULL, `everyDays` INTEGER NOT NULL, `anchorDay` INTEGER NOT NULL, `nextDue` INTEGER NOT NULL, `remindDaysBefore` INTEGER NOT NULL, `remindMinute` INTEGER NOT NULL, `active` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)",
                "CREATE INDEX IF NOT EXISTS `index_bill_nextDue` ON `bill` (`nextDue`)",
                "CREATE TABLE IF NOT EXISTS `savings_goal` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `targetPiasters` INTEGER NOT NULL, `deadline` INTEGER, `createdAt` INTEGER NOT NULL)",
                "CREATE TABLE IF NOT EXISTS `savings_entry` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `goalId` INTEGER NOT NULL, `amountPiasters` INTEGER NOT NULL, `at` INTEGER NOT NULL, `note` TEXT NOT NULL, FOREIGN KEY(`goalId`) REFERENCES `savings_goal`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                "CREATE INDEX IF NOT EXISTS `index_savings_entry_goalId` ON `savings_entry` (`goalId`)",
            ).forEach { execSQL(it) }
            execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
            execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'ac5282fcb2a0f4c8239fe7415cda58bb')")
            execSQL("INSERT INTO expense (amountPiasters, categoryId, note, date, billId, createdAt) VALUES (3550, NULL, 'coffee', 20430, NULL, 1)")
            execSQL("PRAGMA user_version = 3")
            close()
        }

        val database = Room.databaseBuilder<AppDatabase>(name = file.absolutePath).buildDayloDatabase(Dispatchers.IO)
        try {
            assertEquals(listOf("coffee"), database.backupDao().expenses().map { it.note })

            // The new library tables work, and the search index follows the notes.
            database.bookDao().insert(
                BookEntity(
                    title = "Meditations", author = "", status = "reading", totalPages = 254, currentPage = 1,
                    rating = null, startedOn = null, finishedOn = null, createdAt = 1, updatedAt = 1,
                ),
            )
            assertEquals("Meditations", database.bookDao().observeReadingNow().first()?.title)
            val id = database.noteDao().insert(
                NoteEntity(kind = "link", title = "Room", body = "", url = "https://developer.android.com", pinned = false, createdAt = 1, updatedAt = 1, searchText = "room developer android com"),
            )
            assertEquals(listOf(id), database.noteDao().observe("andr*", null).first().map { it.id })
        } finally {
            database.close()
            file.delete()
        }
    }
}
