package app.daylo.core.database

import androidx.room3.Room
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest

/** A phone with the phase 5 database (version 5) keeps its expenses and gains the receipt column. */
class Migration5To6Test {
    @Test
    fun version5UpgradesToVersion6WithoutLosingData() = runTest {
        val file = File.createTempFile("daylo-migration", ".db").apply { delete(); deleteOnExit() }
        createDatabaseFromSchema(
            file,
            version = 5,
            fill = listOf(
                "INSERT INTO expense (amountPiasters, categoryId, note, date, billId, createdAt) VALUES (3550, NULL, 'coffee', 20430, NULL, 1)",
            ),
        )

        val database = Room.databaseBuilder<AppDatabase>(name = file.absolutePath).buildDayloDatabase(Dispatchers.IO)
        try {
            val dao = database.expenseDao()
            val old = database.backupDao().expenses().single()
            assertEquals("coffee", old.note)
            assertNull(old.receipt)

            dao.update(old.copy(receipt = "receipt.jpg"))
            assertEquals("receipt.jpg", dao.byId(old.id)?.receipt)
        } finally {
            database.close()
            file.delete()
        }
    }
}
