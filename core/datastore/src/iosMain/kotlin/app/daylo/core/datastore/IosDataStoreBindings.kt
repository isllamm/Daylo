package app.daylo.core.datastore

import app.daylo.core.common.documentsDirectoryPath
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides

@BindingContainer
@ContributesTo(AppScope::class)
object IosDataStoreBindings {
    @Provides
    fun provideSettingsFile(): SettingsFile = SettingsFile("${documentsDirectoryPath()}/$SETTINGS_FILE_NAME")
}
