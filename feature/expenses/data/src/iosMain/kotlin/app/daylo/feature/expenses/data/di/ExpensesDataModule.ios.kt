package app.daylo.feature.expenses.data.di

import app.daylo.feature.expenses.domain.repository.NotificationListenerAccess
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformExpensesDataModule: Module = module {
    single<NotificationListenerAccess> {
        object : NotificationListenerAccess {
            override val isSupported: Boolean = false
            override fun isEnabled(): Boolean = false
            override fun openSettings() = Unit
        }
    }
}
