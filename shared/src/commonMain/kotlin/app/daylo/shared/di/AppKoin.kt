package app.daylo.shared.di

import app.daylo.core.ai.DefaultAiApiKey
import app.daylo.core.ai.di.aiModule
import app.daylo.core.ai.di.platformAiModule
import app.daylo.core.backup.di.backupModule
import app.daylo.core.common.di.commonModule
import app.daylo.core.database.di.databaseModule
import app.daylo.core.database.di.platformDatabaseModule
import app.daylo.core.datastore.di.dataStoreModule
import app.daylo.core.datastore.di.platformDataStoreModule
import app.daylo.core.lock.di.lockModule
import app.daylo.core.lock.di.platformLockModule
import app.daylo.core.reminders.ReminderSystemTexts
import app.daylo.core.reminders.di.platformRemindersModule
import app.daylo.core.reminders.di.remindersModule
import app.daylo.core.ui.di.uiModule
import app.daylo.feature.assistant.data.di.assistantDataModule
import app.daylo.feature.assistant.presentation.di.assistantPresentationModule
import app.daylo.feature.bills.data.di.billsDataModule
import app.daylo.feature.bills.presentation.di.billsPresentationModule
import app.daylo.feature.expenses.data.di.expensesDataModule
import app.daylo.feature.expenses.presentation.di.expensesPresentationModule
import app.daylo.feature.medicine.data.di.medicineDataModule
import app.daylo.feature.medicine.presentation.di.medicinePresentationModule
import app.daylo.feature.notes.data.di.notesDataModule
import app.daylo.feature.notes.presentation.di.notesPresentationModule
import app.daylo.feature.prayer.data.di.prayerDataModule
import app.daylo.feature.prayer.presentation.di.prayerPresentationModule
import app.daylo.feature.reading.data.di.readingDataModule
import app.daylo.feature.reading.presentation.di.readingPresentationModule
import app.daylo.feature.rituals.data.di.ritualsDataModule
import app.daylo.feature.rituals.presentation.di.ritualsPresentationModule
import app.daylo.feature.savings.data.di.savingsDataModule
import app.daylo.feature.savings.presentation.di.savingsPresentationModule
import app.daylo.feature.settings.data.di.settingsDataModule
import app.daylo.feature.settings.presentation.di.settingsPresentationModule
import app.daylo.feature.today.data.di.todayDataModule
import app.daylo.feature.today.presentation.di.todayPresentationModule
import app.daylo.feature.water.data.di.waterDataModule
import app.daylo.feature.water.presentation.di.waterPresentationModule
import app.daylo.feature.workout.data.di.workoutDataModule
import app.daylo.feature.workout.presentation.di.workoutPresentationModule
import app.daylo.shared.reminders.AppReminderTexts
import app.daylo.shared.widget.CoreWidgetSources
import app.daylo.shared.widget.TodaySummarySource
import org.koin.core.module.Module
import org.koin.dsl.module

val sharedModule = module {
    single<ReminderSystemTexts> { AppReminderTexts(get()) }
    single { TodaySummarySource(get(), get(), get(), get(), get(), get(), get()) }
    single { CoreWidgetSources(get(), get(), get(), get(), get(), get(), get(), get()) }
}

fun appModules(defaultAiApiKey: String? = null): List<Module> = listOf(
    commonModule,
    platformDatabaseModule,
    databaseModule,
    platformDataStoreModule,
    dataStoreModule,
    uiModule,
    platformRemindersModule,
    remindersModule,
    backupModule,
    platformLockModule,
    lockModule,
    platformAiModule,
    module { single { DefaultAiApiKey(defaultAiApiKey) } },
    aiModule,
    medicineDataModule,
    medicinePresentationModule,
    waterDataModule,
    waterPresentationModule,
    workoutDataModule,
    workoutPresentationModule,
    expensesDataModule,
    expensesPresentationModule,
    billsDataModule,
    billsPresentationModule,
    savingsDataModule,
    savingsPresentationModule,
    readingDataModule,
    readingPresentationModule,
    notesDataModule,
    notesPresentationModule,
    prayerDataModule,
    prayerPresentationModule,
    ritualsDataModule,
    ritualsPresentationModule,
    todayDataModule,
    todayPresentationModule,
    settingsDataModule,
    settingsPresentationModule,
    assistantDataModule,
    assistantPresentationModule,
    sharedModule,
)
