package app.daylo.core.datastore

import android.content.Context
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides

@BindingContainer
@ContributesTo(AppScope::class)
object AndroidDataStoreBindings {
    @Provides
    fun provideSettingsFile(context: Context): SettingsFile =
        SettingsFile(context.applicationContext.filesDir.resolve("datastore/$SETTINGS_FILE_NAME").absolutePath)
}
