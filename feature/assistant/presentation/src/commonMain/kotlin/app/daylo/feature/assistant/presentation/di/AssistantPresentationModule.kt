package app.daylo.feature.assistant.presentation.di

import app.daylo.feature.assistant.domain.model.AssistantContext
import app.daylo.feature.assistant.presentation.AssistantStore
import app.daylo.feature.assistant.presentation.AssistantViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val assistantPresentationModule = module {
    viewModel { params ->
        AssistantViewModel(
            AssistantStore(
                context = params.get<AssistantContext>(),
                observeStatus = get(),
                sendMessage = get(),
                confirmAction = get(),
                switchToLite = get(),
                pickPhoto = get(),
            ),
        )
    }
}
