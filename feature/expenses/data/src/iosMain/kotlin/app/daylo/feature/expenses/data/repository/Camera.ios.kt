package app.daylo.feature.expenses.data.repository

import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.openCameraPicker

internal actual suspend fun openCamera(): PlatformFile? = FileKit.openCameraPicker()
