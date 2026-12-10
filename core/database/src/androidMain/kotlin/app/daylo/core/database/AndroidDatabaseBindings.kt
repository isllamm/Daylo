package app.daylo.core.database

import android.content.Context
import androidx.room3.Room
import androidx.room3.RoomDatabase
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides

@BindingContainer
@ContributesTo(AppScope::class)
object AndroidDatabaseBindings {
    @Provides
    fun provideDatabaseBuilder(context: Context): RoomDatabase.Builder<AppDatabase> {
        val app = context.applicationContext
        return Room.databaseBuilder<AppDatabase>(app, app.getDatabasePath(DATABASE_NAME).absolutePath)
    }
}
