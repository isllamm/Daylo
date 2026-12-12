package app.daylo.feature.notes.presentation

import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.notes.domain.usecase.ReceiveShareUseCase

class ShareStore(
    private val receiveShare: ReceiveShareUseCase,
) : BaseUdfStore<ShareState, ShareIntent, ShareEffect>(ShareState()) {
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

class ShareViewModel(store: ShareStore) :
    UdfViewModel<ShareState, ShareIntent, ShareEffect>(store)
