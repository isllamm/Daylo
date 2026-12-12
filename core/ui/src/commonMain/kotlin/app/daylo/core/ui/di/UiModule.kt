package app.daylo.core.ui.di

import app.daylo.core.ui.AppText
import org.koin.dsl.module

val uiModule = module {
    single { AppText(get()) }
}
