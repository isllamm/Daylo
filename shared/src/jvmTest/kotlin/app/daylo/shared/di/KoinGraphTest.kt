package app.daylo.shared.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.room3.Room
import androidx.room3.RoomDatabase
import app.daylo.core.ai.AiClient
import app.daylo.core.ai.AiConfigRepository
import app.daylo.core.backup.BackupService
import app.daylo.core.common.settings.SettingsRepository
import app.daylo.core.database.AppDatabase
import app.daylo.core.database.seed.DatabaseSeeder
import app.daylo.core.datastore.SettingsFile
import app.daylo.core.lock.AppLock
import app.daylo.core.lock.DeviceLock
import app.daylo.core.lock.LockSupport
import app.daylo.core.reminders.BatteryOptimization
import app.daylo.core.reminders.NotificationAccess
import app.daylo.core.reminders.PlannedReminder
import app.daylo.core.reminders.ReminderCapacity
import app.daylo.core.reminders.ReminderChannel
import app.daylo.core.reminders.ReminderEngine
import app.daylo.core.reminders.ReminderId
import app.daylo.core.reminders.ReminderScheduler
import app.daylo.core.reminders.ReminderSource
import app.daylo.core.testing.FakeNotificationAccess
import app.daylo.core.testing.runViewModelTest
import app.daylo.core.ui.AppText
import app.daylo.feature.assistant.api.MedicineExtractor
import app.daylo.feature.assistant.api.NoteOrganizer
import app.daylo.feature.assistant.api.ReceiptScanner
import app.daylo.feature.assistant.domain.model.AssistantContext
import app.daylo.feature.assistant.presentation.AssistantViewModel
import app.daylo.feature.bills.api.BillsAssistantApi
import app.daylo.feature.bills.presentation.BillEditViewModel
import app.daylo.feature.bills.presentation.BillsViewModel
import app.daylo.feature.expenses.api.ExpensesAssistantApi
import app.daylo.feature.expenses.presentation.ExpenseEditViewModel
import app.daylo.feature.expenses.presentation.ExpensesViewModel
import app.daylo.feature.medicine.api.MedicineAssistantApi
import app.daylo.feature.medicine.presentation.MedicineDetailViewModel
import app.daylo.feature.medicine.presentation.MedicineEditViewModel
import app.daylo.feature.medicine.presentation.MedicineViewModel
import app.daylo.feature.notes.api.NotesAssistantApi
import app.daylo.feature.notes.presentation.NoteEditViewModel
import app.daylo.feature.notes.presentation.NotesViewModel
import app.daylo.feature.notes.presentation.ShareViewModel
import app.daylo.feature.prayer.api.PrayerToday
import app.daylo.feature.prayer.presentation.PrayerViewModel
import app.daylo.feature.prayer.presentation.settings.PrayerSettingsViewModel
import app.daylo.feature.reading.api.ReadingAssistantApi
import app.daylo.feature.reading.presentation.BookEditViewModel
import app.daylo.feature.reading.presentation.ReadingViewModel
import app.daylo.feature.rituals.api.RitualsToday
import app.daylo.feature.rituals.presentation.RitualsViewModel
import app.daylo.feature.savings.api.SavingsAssistantApi
import app.daylo.feature.savings.presentation.SavingsGoalEditViewModel
import app.daylo.feature.savings.presentation.SavingsGoalViewModel
import app.daylo.feature.savings.presentation.SavingsViewModel
import app.daylo.feature.settings.presentation.SettingsViewModel
import app.daylo.feature.settings.presentation.ai.AiSettingsViewModel
import app.daylo.feature.settings.presentation.backup.BackupViewModel
import app.daylo.feature.today.presentation.TodayViewModel
import app.daylo.feature.water.api.WaterAssistantApi
import app.daylo.feature.water.presentation.WaterSettingsViewModel
import app.daylo.feature.water.presentation.WaterViewModel
import app.daylo.feature.workout.api.WorkoutAssistantApi
import app.daylo.feature.workout.presentation.ExerciseEditViewModel
import app.daylo.feature.workout.presentation.WorkoutDetailViewModel
import app.daylo.feature.workout.presentation.WorkoutLogViewModel
import app.daylo.feature.workout.presentation.WorkoutViewModel
import app.daylo.shared.widget.CoreWidgetSources
import app.daylo.shared.widget.TodaySummarySource
import kotlinx.coroutines.cancel
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.io.path.createTempDirectory
import kotlin.reflect.KClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.time.Duration.Companion.days

class KoinGraphTest {
    @Test
    fun koinGraphResolvesAllServicesMultibindingsAndViewModels() = runViewModelTest {
        val tempDir = createTempDirectory("daylo-koin-test")
        val testPlatformModule = module {
            single<RoomDatabase.Builder<AppDatabase>> { Room.inMemoryDatabaseBuilder<AppDatabase>() }
            single { SettingsFile(tempDir.resolve("settings.preferences_pb").toAbsolutePath().toString()) }
            single<NotificationAccess> { FakeNotificationAccess() }
            single<BatteryOptimization> {
                object : BatteryOptimization {
                    override val isSupported: Boolean = false
                    override fun isIgnored(): Boolean = true
                    override fun openSettings() = Unit
                }
            }
            single<ReminderScheduler> {
                object : ReminderScheduler {
                    override val capacity = ReminderCapacity(
                        horizon = 7.days,
                        maxPending = null,
                        repeatingTriggers = false,
                    )
                    override suspend fun replaceAll(reminders: List<PlannedReminder>, channelNames: Map<ReminderChannel, String>) = Unit
                    override suspend fun showNow(reminder: PlannedReminder, channelName: String) = Unit
                    override suspend fun dismiss(id: ReminderId) = Unit
                }
            }
            single<DeviceLock> {
                object : DeviceLock {
                    override suspend fun support(): LockSupport = LockSupport.Ready
                    override suspend fun confirm(): Boolean = true
                    override fun hidePreviews(hide: Boolean) = Unit
                }
            }
        }

        val app = koinApplication {
            modules(appModules() + testPlatformModule)
        }
        val koin = app.koin
        val vmStore = ViewModelStore()
        var keyCounter = 0
        fun <T : ViewModel> resolveVm(cls: KClass<T>, resolve: () -> T): T {
            val key = "vm-${keyCounter++}"
            val provider = ViewModelProvider.create(
                store = vmStore,
                factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <V : ViewModel> create(modelClass: KClass<V>, extras: CreationExtras): V =
                        resolve() as V
                },
            )
            return provider[key, cls].also { assertNotNull(it) }
        }
        try {
            assertNotNull(koin.get<ReminderEngine>())
            assertNotNull(koin.get<AppLock>())
            assertNotNull(koin.get<BackupService>())
            assertNotNull(koin.get<TodaySummarySource>())
            assertNotNull(koin.get<CoreWidgetSources>())
            assertNotNull(koin.get<SettingsRepository>())
            assertNotNull(koin.get<AppText>())
            assertNotNull(koin.get<AiClient>())
            assertNotNull(koin.get<AiConfigRepository>())
            assertNotNull(koin.get<ReceiptScanner>())
            assertNotNull(koin.get<MedicineExtractor>())
            assertNotNull(koin.get<NoteOrganizer>())
            assertNotNull(koin.get<MedicineAssistantApi>())
            assertNotNull(koin.get<WaterAssistantApi>())
            assertNotNull(koin.get<ExpensesAssistantApi>())
            assertNotNull(koin.get<BillsAssistantApi>())
            assertNotNull(koin.get<ReadingAssistantApi>())
            assertNotNull(koin.get<NotesAssistantApi>())
            assertNotNull(koin.get<SavingsAssistantApi>())
            assertNotNull(koin.get<WorkoutAssistantApi>())
            assertNotNull(koin.get<PrayerToday>())
            assertNotNull(koin.get<RitualsToday>())

            assertEquals(
                setOf("medicine", "water", "bill", "backup", "prayer"),
                koin.getAll<ReminderSource>().map { it.owner }.toSet(),
            )
            assertEquals(1, koin.getAll<DatabaseSeeder>().size)

            // Parameterless ViewModels (16)
            resolveVm(TodayViewModel::class) { koin.get() }
            resolveVm(PrayerViewModel::class) { koin.get() }
            resolveVm(PrayerSettingsViewModel::class) { koin.get() }
            resolveVm(RitualsViewModel::class) { koin.get() }
            resolveVm(SettingsViewModel::class) { koin.get() }
            resolveVm(AiSettingsViewModel::class) { koin.get() }
            resolveVm(BackupViewModel::class) { koin.get() }
            resolveVm(MedicineViewModel::class) { koin.get() }
            resolveVm(WaterViewModel::class) { koin.get() }
            resolveVm(WaterSettingsViewModel::class) { koin.get() }
            resolveVm(ExpensesViewModel::class) { koin.get() }
            resolveVm(BillsViewModel::class) { koin.get() }
            resolveVm(SavingsViewModel::class) { koin.get() }
            resolveVm(ReadingViewModel::class) { koin.get() }
            resolveVm(NotesViewModel::class) { koin.get() }
            resolveVm(ShareViewModel::class) { koin.get() }
            resolveVm(WorkoutViewModel::class) { koin.get() }

            // Parameterized ViewModels (11)
            resolveVm(MedicineDetailViewModel::class) { koin.get { parametersOf(1L) } }
            resolveVm(MedicineEditViewModel::class) { koin.get { parametersOf(null) } }
            resolveVm(MedicineEditViewModel::class) { koin.get { parametersOf(1L) } }
            resolveVm(ExpenseEditViewModel::class) { koin.get { parametersOf(null) } }
            resolveVm(ExpenseEditViewModel::class) { koin.get { parametersOf(1L) } }
            resolveVm(BillEditViewModel::class) { koin.get { parametersOf(null) } }
            resolveVm(BillEditViewModel::class) { koin.get { parametersOf(1L) } }
            resolveVm(SavingsGoalViewModel::class) { koin.get { parametersOf(1L) } }
            resolveVm(SavingsGoalEditViewModel::class) { koin.get { parametersOf(null) } }
            resolveVm(SavingsGoalEditViewModel::class) { koin.get { parametersOf(1L) } }
            resolveVm(BookEditViewModel::class) { koin.get { parametersOf(null) } }
            resolveVm(BookEditViewModel::class) { koin.get { parametersOf(1L) } }
            resolveVm(NoteEditViewModel::class) { koin.get { parametersOf(null, false) } }
            resolveVm(NoteEditViewModel::class) { koin.get { parametersOf(1L, true) } }
            resolveVm(WorkoutLogViewModel::class) { koin.get { parametersOf(1L) } }
            resolveVm(WorkoutDetailViewModel::class) { koin.get { parametersOf(1L) } }
            resolveVm(ExerciseEditViewModel::class) { koin.get { parametersOf(null) } }
            resolveVm(ExerciseEditViewModel::class) { koin.get { parametersOf(1L) } }
            resolveVm(AssistantViewModel::class) { koin.get { parametersOf(AssistantContext.Today) } }
        } finally {
            vmStore.clear()
            koin.get<AppDatabase>().close()
            app.close()
            tempDir.toFile().deleteRecursively()
        }
        backgroundScope.cancel()
    }
}
