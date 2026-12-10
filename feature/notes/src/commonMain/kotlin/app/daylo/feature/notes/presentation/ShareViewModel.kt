package app.daylo.feature.notes.presentation

import androidx.lifecycle.ViewModel
import app.daylo.core.ui.MviViewModel
import app.daylo.feature.notes.domain.ReceiveShare
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey

/** Receives text shared to Daylo from another app. The app shell shows the result. */
data class ShareState(val working: Boolean = false)

sealed interface ShareIntent {
    data class Receive(val text: String, val subject: String?) : ShareIntent
}

sealed interface ShareEffect {
    /** [isNew] is false when the same link was saved before. */
    data class Saved(val noteId: Long, val isNew: Boolean) : ShareEffect
}

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class ShareViewModel(
    private val receiveShare: ReceiveShare,
) : MviViewModel<ShareState, ShareIntent, ShareEffect>(ShareState()) {
    override suspend fun handle(intent: ShareIntent) {
        when (intent) {
            is ShareIntent.Receive -> {
                reduce { copy(working = true) }
                try {
                    receiveShare(intent.text, intent.subject)?.let { send(ShareEffect.Saved(it.noteId, it.isNew)) }
                } finally {
                    reduce { copy(working = false) }
                }
            }
        }
    }
}
