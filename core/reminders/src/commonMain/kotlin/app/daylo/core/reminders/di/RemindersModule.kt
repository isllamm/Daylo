package app.daylo.core.reminders.di

import app.daylo.core.reminders.ReminderEngine
import app.daylo.core.reminders.ReminderSource
import org.koin.core.module.Module
import org.koin.dsl.module

expect val platformRemindersModule: Module

val remindersModule = module {
    single {
        ReminderEngine(
            sources = getAll<ReminderSource>().toSet(),
            scheduler = get(),
            snoozes = get(),
            clock = get(),
            systemTexts = get(),
            settings = get(),
        )
    }
}
