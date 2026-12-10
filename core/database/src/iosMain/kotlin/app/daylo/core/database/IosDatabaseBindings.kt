package app.daylo.core.database

import androidx.room3.Room
import androidx.room3.RoomDatabase
import app.daylo.core.common.documentsDirectoryPath
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides

@BindingContainer
@ContributesTo(AppScope::class)
object IosDatabaseBindings {
    @Provides
    fun provideDatabaseBuilder(): RoomDatabase.Builder<AppDatabase> =
        Room.databaseBuilder<AppDatabase>(name = "${documentsDirectoryPath()}/$DATABASE_NAME")
}
