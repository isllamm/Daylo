package app.daylo.feature.medicine.presentation

import app.cash.turbine.test
import app.daylo.core.reminders.ReminderChannel
import app.daylo.core.testing.FakeNotificationAccess
import app.daylo.core.testing.FakeSettingsRepository
import app.daylo.core.testing.TestAppClock
import app.daylo.core.testing.runStoreTest
import app.daylo.core.ui.AppText
import app.daylo.feature.medicine.domain.model.DoseAnswer
import app.daylo.feature.medicine.domain.model.DoseRecord
import app.daylo.feature.medicine.domain.model.DoseState
import app.daylo.feature.medicine.domain.model.Medicine
import app.daylo.feature.medicine.domain.model.MedicineDraft
import app.daylo.feature.medicine.domain.model.StockChange
import app.daylo.feature.medicine.domain.repository.MedicineNotificationGateway
import app.daylo.feature.medicine.domain.repository.MedicineRepository
import app.daylo.feature.medicine.domain.repository.RefillAlert
import app.daylo.feature.medicine.domain.usecase.AnswerDoseUseCase
import app.daylo.feature.medicine.domain.usecase.CheckMedicineNotificationsUseCase
import app.daylo.feature.medicine.domain.usecase.GetMedicineUseCase
import app.daylo.feature.medicine.domain.usecase.ObserveDoseRecordsUseCase
import app.daylo.feature.medicine.domain.usecase.ObserveMedicinesUseCase
import app.daylo.feature.medicine.domain.usecase.RequestMedicineNotificationsUseCase
import app.daylo.feature.medicine.domain.usecase.SaveMedicineUseCase
import app.daylo.feature.medicine.presentation.reminders.MedicineReminderSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

class MedicineStoreTest {
    private val clock = TestAppClock(LocalDateTime(2026, 12, 10, 9, 0))
    private val repository = InMemoryMedicineRepository()
    private val noAlert = object : RefillAlert {
        override suspend fun send(medicine: Medicine) = Unit
    }

    private fun createStore(notifications: FakeNotificationAccess = FakeNotificationAccess()): MedicineStore {
        val gateway = object : MedicineNotificationGateway {
            override suspend fun isAllowed(): Boolean = notifications.isAllowed()
            override suspend fun request(openSettingsIfBlocked: Boolean): Boolean = notifications.request(openSettingsIfBlocked)
        }
        return MedicineStore(
            observeMedicines = ObserveMedicinesUseCase(repository),
            observeDoseRecords = ObserveDoseRecordsUseCase(repository),
            answerDose = AnswerDoseUseCase(repository, clock, noAlert),
            checkNotifications = CheckMedicineNotificationsUseCase(gateway),
            requestNotifications = RequestMedicineNotificationsUseCase(gateway),
            clock = clock,
        )
    }

    @Test
    fun showsTodaysDosesAndTheWeek() = runStoreTest {
        repository.add("Vitamin D", times = listOf(LocalTime(8, 0), LocalTime(20, 0)), stock = 3, refillAt = 5)
        val store = createStore().apply { attach(backgroundScope) }
        val state = store.state.value
        assertFalse(state.loading)
        assertEquals(listOf(DoseState.Due, DoseState.Upcoming), state.doses.map { it.state })
        assertEquals(7, state.week.size)
        assertEquals(LocalDate(2026, 12, 10), state.week.single { it.isToday }.date)
        assertTrue(state.medicines.single().needsRefill)
    }

    @Test
    fun takeMarksTheDoseAndSaysSo() = runStoreTest {
        val vitamin = repository.add("Vitamin D")
        val store = createStore().apply { attach(backgroundScope) }
        store.effects.test {
            store.onIntent(MedicineIntent.Take(vitamin.id, LocalTime(8, 0)))
            assertEquals(MedicineEffect.Taken("Vitamin D"), awaitItem())
        }
        assertEquals(DoseState.Taken, store.state.value.doses.single().state)

        store.onIntent(MedicineIntent.Undo(vitamin.id, LocalTime(8, 0)))
        assertEquals(DoseState.Due, store.state.value.doses.single().state)
    }

    @Test
    fun showsWhenNotificationsAreOff() = runStoreTest {
        val notifications = FakeNotificationAccess(allowed = false)
        val store = createStore(notifications).apply { attach(backgroundScope) }
        assertTrue(store.state.value.notificationsOff)
        store.onIntent(MedicineIntent.TurnOnNotifications)
        assertFalse(store.state.value.notificationsOff)
        assertEquals(1, notifications.requests)
    }

    @Test
    fun editStoreTogglesSavesAndLoadsStrongAlert() = runStoreTest {
        val editStore = MedicineEditStore(
            medicineId = null,
            getMedicine = GetMedicineUseCase(repository),
            saveMedicine = SaveMedicineUseCase(repository, clock),
        ).apply { attach(backgroundScope) }

        editStore.onIntent(MedicineEditIntent.Name("Aspirin"))
        editStore.onIntent(MedicineEditIntent.StrongAlert(true))
        assertTrue(editStore.state.value.strongAlert)

        editStore.effects.test {
            editStore.onIntent(MedicineEditIntent.Save)
            assertEquals(MedicineEditEffect.Done, awaitItem())
        }

        val saved = repository.medicines().single()
        assertTrue(saved.strongAlert)

        val reloadStore = MedicineEditStore(
            medicineId = saved.id,
            getMedicine = GetMedicineUseCase(repository),
            saveMedicine = SaveMedicineUseCase(repository, clock),
        ).apply { attach(backgroundScope) }
        testScheduler.advanceUntilIdle()
        assertTrue(reloadStore.state.value.strongAlert)
    }

    @Test
    fun reminderSourceUsesMedicineAlertChannelWhenStrongAlertIsOn() = runStoreTest {
        repository.add("Vitamin D", strongAlert = false)
        repository.add("Heart Pill", strongAlert = true)

        val source = MedicineReminderSource(
            repository = repository,
            answerDose = AnswerDoseUseCase(repository, clock, noAlert),
            text = AppText(FakeSettingsRepository()),
        )
        val rules = source.rules(LocalDate(2026, 12, 10)).associateBy { it.key }
        assertEquals(ReminderChannel.Medicine, rules.getValue("medicine:1").channel)
        assertEquals(ReminderChannel.MedicineAlert, rules.getValue("medicine:2").channel)
        assertTrue(ReminderChannel.MedicineAlert in source.channelNames())
    }

    private class InMemoryMedicineRepository : MedicineRepository {
        val medicines = MutableStateFlow<List<Medicine>>(emptyList())
        val records = MutableStateFlow<List<DoseRecord>>(emptyList())
        private var nextId = 1L

        fun add(
            name: String,
            times: List<LocalTime> = listOf(LocalTime(8, 0)),
            stock: Int? = null,
            refillAt: Int = 5,
            strongAlert: Boolean = false,
        ): Medicine {
            val medicine = Medicine(nextId++, name, "", times, DayOfWeek.entries.toSet(), 1, stock, refillAt, LocalDate(2026, 1, 1), null, strongAlert)
            medicines.update { it + medicine }
            return medicine
        }

        override fun observeMedicines(): Flow<List<Medicine>> = medicines
        override fun observeRecords(from: LocalDate, to: LocalDate): Flow<List<DoseRecord>> =
            records.map { list -> list.filter { it.date in from..to } }
        override fun observeRecordChanges(): Flow<Unit> = records.map { }
        override suspend fun medicines(): List<Medicine> = medicines.value
        override suspend fun medicine(id: Long): Medicine? = medicines.value.firstOrNull { it.id == id }
        override suspend fun records(from: LocalDate): List<DoseRecord> = records.value.filter { it.date >= from }
        override suspend fun record(medicineId: Long, date: LocalDate, time: LocalTime): DoseRecord? =
            records.value.firstOrNull { it.medicineId == medicineId && it.date == date && it.time == time }
        override suspend fun save(id: Long?, draft: MedicineDraft, today: LocalDate, now: Instant): Long {
            val existing = id?.let { medicine(it) }
            val saved = Medicine(
                id = existing?.id ?: nextId++,
                name = draft.name,
                dose = draft.dose,
                times = draft.times,
                days = draft.days,
                perDose = draft.perDose,
                stock = draft.stock,
                refillAt = draft.refillAt,
                startDate = existing?.startDate ?: today,
                endDate = null,
                strongAlert = draft.strongAlert,
            )
            medicines.update { list -> list.filter { it.id != saved.id } + saved }
            return saved.id
        }
        override suspend fun delete(id: Long) = Unit
        override suspend fun answer(medicineId: Long, date: LocalDate, time: LocalTime, answer: DoseAnswer?, now: Instant): StockChange {
            val previous = record(medicineId, date, time)
            records.update { list ->
                val others = list.filter { it != previous }
                if (answer == null) others else others + DoseRecord(medicineId, date, time, answer, now)
            }
            return StockChange(null, null)
        }
        override suspend fun addStock(id: Long, amount: Int) = Unit
    }
}
