package app.daylo.feature.assistant.data.photo

import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.openCameraPicker

internal actual suspend fun openAssistantCamera(): PlatformFile? = FileKit.openCameraPicker()
