package app.daylo.core.reminders

import app.daylo.core.common.AppClock
import app.daylo.core.common.settings.SettingsRepository
import app.daylo.core.database.reminder.ReminderSnoozeDao
import app.daylo.core.database.reminder.ReminderSnoozeEntity
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toLocalDateTime

/**
 * Keeps the phone's waiting notifications in line with the data.
 * Plans again when data or the language changes, when the app opens, after every notification button,
 * when a reminder fires, and when the phone restarts or its time changes (the platform code calls [refresh]).
 */
@Inject
@SingleIn(AppScope::class)
class ReminderEngine(
    private val sources: Set<ReminderSource>,
    private val scheduler: ReminderScheduler,
    private val snoozes: ReminderSnoozeDao,
    private val clock: AppClock,
    private val systemTexts: ReminderSystemTexts,
    private val settings: SettingsRepository,
) {
    private val mutex = Mutex()
    private var scope: CoroutineScope? = null

    /** Starts watching the data. Call once, with a scope that lives as long as the app. */
    @OptIn(FlowPreview::class)
    fun start(scope: CoroutineScope) {
        if (this.scope != null) return
        this.scope = scope
        val triggers = sources.map { it.changes } + settings.settings.map { }
        scope.launch {
            combine(triggers) { }
                .debounce(400.milliseconds)
                .collect { refreshSafely() }
        }
    }

    /** Plans again soon without waiting (for example when the app comes to the front). */
    fun refreshSoon() {
        scope?.launch { refreshSafely() }
    }

    suspend fun refresh() = mutex.withLock {
        val now = clock.now()
        val zone = clock.timeZone()
        val today = now.toLocalDateTime(zone).date
        // Snoozes are kept a day after they end, so a finished snooze does not bring back its follow-up.
        snoozes.deleteEndedBefore((now - 1.days).toEpochMilliseconds())
        val rules = sources.flatMap { it.rules(today) }
        val activeSnoozes = snoozes.all().mapNotNull { it.toSnooze() }
        val plan = ReminderPlanner.plan(rules, activeSnoozes, now, zone, scheduler.capacity, systemTexts.keepAlive())
        scheduler.replaceAll(plan, channelNames())
    }

    /** Asked by the platform right before showing a reminder. */
    suspend fun shouldShow(id: ReminderId): Boolean {
        val source = sources.firstOrNull { it.owner == id.owner } ?: return true
        return source.isDue(id)
    }

    /** A notification button was pressed. */
    suspend fun onAction(id: ReminderId, action: ReminderAction) {
        when (action) {
            ReminderAction.Snooze -> snoozes.put(
                ReminderSnoozeEntity(
                    occurrenceKey = id.occurrenceKey,
                    ruleKey = id.ruleKey,
                    occurrence = id.occurrence.toString(),
                    until = (clock.now() + SNOOZE_MINUTES.minutes).toEpochMilliseconds(),
                ),
            )
            ReminderAction.Taken, ReminderAction.Skip -> {
                sources.firstOrNull { it.owner == id.owner }?.onAction(id, action)
                snoozes.delete(id.occurrenceKey)
            }
        }
        scheduler.dismiss(id)
        refresh()
    }

    /** Shows a notification now in a channel named by a source (or Daylo's general one). */
    suspend fun showNow(reminder: PlannedReminder) {
        scheduler.showNow(reminder, channelNames()[reminder.channel] ?: systemTexts.generalChannelName())
    }

    private suspend fun channelNames(): Map<ReminderChannel, String> =
        sources.fold(mapOf(ReminderChannel.General to systemTexts.generalChannelName())) { names, source ->
            names + source.channelNames()
        }

    private suspend fun refreshSafely() {
        try {
            refresh()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // A failed plan must not crash the app; the next trigger plans again.
            println("Daylo reminders: planning failed: $e")
        }
    }

    companion object {
        const val SNOOZE_MINUTES = 10
    }
}

private fun ReminderSnoozeEntity.toSnooze(): Snooze? {
    val local = runCatching { LocalDateTime.parse(occurrence) }.getOrNull() ?: return null
    return Snooze(ruleKey, local, Instant.fromEpochMilliseconds(until))
}
