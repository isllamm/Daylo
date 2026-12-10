package app.daylo.core.database

import androidx.room3.Room
import app.cash.turbine.test
import app.daylo.core.database.category.CategoryEntity
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest

class CategoryDaoTest {
    private val database = Room.inMemoryDatabaseBuilder<AppDatabase>().buildDayloDatabase(Dispatchers.IO)
    private val dao = database.categoryDao()

    @AfterTest
    fun close() = database.close()

    @Test
    fun startsEmpty() = runTest {
        assertEquals(0, dao.count())
    }

    @Test
    fun insertedCategoriesComeBackInOrder() = runTest {
        dao.observeAll().test {
            assertEquals(emptyList(), awaitItem())
            dao.insertAll(
                listOf(
                    CategoryEntity(key = "home", name = "Home", icon = "home", colorArgb = 0xFFB98CFF, sortOrder = 2),
                    CategoryEntity(key = "food", name = "Food", icon = "food", colorArgb = 0xFFFF8A1F, sortOrder = 1),
                ),
            )
            assertEquals(listOf("food", "home"), awaitItem().map { it.key })
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(2, dao.count())
    }
}
