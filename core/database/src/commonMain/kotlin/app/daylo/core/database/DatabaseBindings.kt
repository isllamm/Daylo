package app.daylo.core.database

import androidx.room3.RoomDatabase
import app.daylo.core.common.AppDispatchers
import app.daylo.core.database.category.CategoryDao
import app.daylo.core.database.medicine.DoseLogDao
import app.daylo.core.database.medicine.MedicineDao
import app.daylo.core.database.reminder.ReminderSnoozeDao
import app.daylo.core.database.water.WaterDao
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

/** The platform code gives a database builder (it knows where files go); this turns it into the database and DAOs. */
@BindingContainer
@ContributesTo(AppScope::class)
object DatabaseBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun provideAppDatabase(builder: RoomDatabase.Builder<AppDatabase>, dispatchers: AppDispatchers): AppDatabase =
        builder.buildDayloDatabase(dispatchers.io)

    @Provides
    fun provideCategoryDao(database: AppDatabase): CategoryDao = database.categoryDao()

    @Provides
    fun provideMedicineDao(database: AppDatabase): MedicineDao = database.medicineDao()

    @Provides
    fun provideDoseLogDao(database: AppDatabase): DoseLogDao = database.doseLogDao()

    @Provides
    fun provideWaterDao(database: AppDatabase): WaterDao = database.waterDao()

    @Provides
    fun provideReminderSnoozeDao(database: AppDatabase): ReminderSnoozeDao = database.reminderSnoozeDao()
}
