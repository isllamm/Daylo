package app.daylo.feature.prayer.presentation.reminders

import app.daylo.core.common.AppClock
import app.daylo.core.reminders.ReminderAction
import app.daylo.core.reminders.ReminderButton
import app.daylo.core.reminders.ReminderChannel
import app.daylo.core.reminders.ReminderId
import app.daylo.core.reminders.ReminderRule
import app.daylo.core.reminders.ReminderSchedule
import app.daylo.core.reminders.ReminderSound
import app.daylo.core.reminders.ReminderSource
import app.daylo.core.reminders.ReminderText
import app.daylo.core.ui.AppText
import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.prayer.domain.model.PrayerAlertMode
import app.daylo.feature.prayer.domain.model.PrayerSettings
import app.daylo.feature.prayer.domain.model.PrayerSoundChoice
import app.daylo.feature.prayer.domain.rules.EgyptAndArabCities
import app.daylo.feature.prayer.domain.rules.PrayerTimeCalculator
import app.daylo.feature.prayer.domain.usecase.ObservePrayerSettingsUseCase
import app.daylo.feature.prayer.domain.usecase.TogglePrayerPrayedUseCase
import app.daylo.feature.prayer.presentation.resources.Res
import app.daylo.feature.prayer.presentation.resources.prayer_action_prayed
import app.daylo.feature.prayer.presentation.resources.prayer_action_snooze
import app.daylo.feature.prayer.presentation.resources.prayer_action_stop
import app.daylo.feature.prayer.presentation.resources.prayer_channel_alarm
import app.daylo.feature.prayer.presentation.resources.prayer_channel_normal
import app.daylo.feature.prayer.presentation.resources.prayer_name_asr
import app.daylo.feature.prayer.presentation.resources.prayer_name_dhuhr
import app.daylo.feature.prayer.presentation.resources.prayer_name_fajr
import app.daylo.feature.prayer.presentation.resources.prayer_name_isha
import app.daylo.feature.prayer.presentation.resources.prayer_name_maghrib
import app.daylo.feature.prayer.presentation.resources.prayer_name_sunrise
import app.daylo.feature.prayer.presentation.resources.prayer_notif_body_normal
import app.daylo.feature.prayer.presentation.resources.prayer_notif_body_takbeer
import app.daylo.feature.prayer.presentation.resources.prayer_notif_pre_body
import app.daylo.feature.prayer.presentation.resources.prayer_notif_pre_title
import app.daylo.feature.prayer.presentation.resources.prayer_notif_title
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

/** Plans exact daily prayer times for the next 14 days, including optional pre-prayer reminders. */
class PrayerReminderSource(
    private val observeSettings: ObservePrayerSettingsUseCase,
    private val togglePrayed: TogglePrayerPrayedUseCase,
    private val clock: AppClock,
    private val text: AppText,
) : ReminderSource {
    override val owner: String = OWNER

    override val changes: Flow<Unit> = observeSettings().map { }

    override suspend fun rules(today: LocalDate): List<ReminderRule> {
        val settings = observeSettings().first()
        val zone = clock.timeZone()
        val language = text.languageTag()
        val city = localizedCity(settings, language)

        val days = (0 until HORIZON_DAYS).map { offset ->
            val date = today.plus(offset, DateTimeUnit.DAY)
            date to PrayerTimeCalculator.calculate(date, zone, settings).times
        }

        val stopLabel = text.get(Res.string.prayer_action_stop)
        val prayedLabel = text.get(Res.string.prayer_action_prayed)
        val snoozeLabel = text.get(Res.string.prayer_action_snooze)

        return buildList {
            for (prayer in PrayerName.entries) {
                val mode = settings.alertModeFor(prayer)
                if (mode == PrayerAlertMode.Off) continue

                val prayerName = localizedPrayerName(prayer)
                val occurrences = days.map { (date, times) -> LocalDateTime(date, times.getValue(prayer)) }
                val sampleTime = occurrences.firstOrNull()?.time?.let { formatTime(it) }.orEmpty()
                val channel = when (mode) {
                    PrayerAlertMode.AlarmBypassSilent -> ReminderChannel.PrayerAlert
                    PrayerAlertMode.Normal -> ReminderChannel.Prayer
                    PrayerAlertMode.Off -> continue
                }
                val sound = when (mode) {
                    PrayerAlertMode.AlarmBypassSilent -> when (settings.sound) {
                        PrayerSoundChoice.Takbeer -> ReminderSound.Takbeer
                        PrayerSoundChoice.SystemAlarm -> ReminderSound.SystemAlarm
                    }
                    PrayerAlertMode.Normal -> ReminderSound.Default
                    PrayerAlertMode.Off -> ReminderSound.Default
                }
                val buttons = buildList {
                    if (mode == PrayerAlertMode.AlarmBypassSilent) {
                        add(ReminderButton(ReminderAction.Stop, stopLabel))
                    }
                    if (prayer.isObligatory) {
                        add(ReminderButton(ReminderAction.Taken, prayedLabel))
                    }
                    add(ReminderButton(ReminderAction.Snooze, snoozeLabel))
                }
                val title = text.get(Res.string.prayer_notif_title, prayerName)
                val body = if (mode == PrayerAlertMode.AlarmBypassSilent) {
                    text.get(Res.string.prayer_notif_body_takbeer, prayerName, city)
                } else {
                    text.get(Res.string.prayer_notif_body_normal, sampleTime, city)
                }
                add(
                    ReminderRule(
                        key = "$OWNER:${prayer.name}",
                        channel = channel,
                        schedule = ReminderSchedule.ExactDates(occurrences),
                        text = ReminderText(title = title, body = body),
                        buttons = buttons,
                        sound = sound,
                    ),
                )

                val preMin = settings.preReminderMinutes
                if (preMin > 0 && prayer.isObligatory) {
                    val preOccurrences = occurrences.map { occ ->
                        (occ.toInstant(zone) - preMin.minutes).toLocalDateTime(zone)
                    }
                    add(
                        ReminderRule(
                            key = "$OWNER:$PRE_PREFIX${prayer.name}",
                            channel = ReminderChannel.Prayer,
                            schedule = ReminderSchedule.ExactDates(preOccurrences),
                            text = ReminderText(
                                title = text.get(Res.string.prayer_notif_pre_title, prayerName, text.number(preMin.toLong())),
                                body = text.get(Res.string.prayer_notif_pre_body, sampleTime),
                            ),
                            buttons = listOf(ReminderButton(ReminderAction.Stop, stopLabel)),
                            sound = ReminderSound.Default,
                        ),
                    )
                }
            }
        }
    }

    override suspend fun channelNames(): Map<ReminderChannel, String> = mapOf(
        ReminderChannel.PrayerAlert to text.get(Res.string.prayer_channel_alarm),
        ReminderChannel.Prayer to text.get(Res.string.prayer_channel_normal),
    )

    override suspend fun isDue(id: ReminderId): Boolean {
        val prayer = prayerOf(id) ?: return false
        val settings = observeSettings().first()
        return settings.alertModeFor(prayer) != PrayerAlertMode.Off
    }

    override suspend fun onAction(id: ReminderId, action: ReminderAction) {
        if (action == ReminderAction.Taken) {
            val prayer = prayerOf(id) ?: return
            togglePrayed(id.occurrence.date, prayer, true)
        }
    }

    private suspend fun localizedPrayerName(prayer: PrayerName): String = text.get(
        when (prayer) {
            PrayerName.Fajr -> Res.string.prayer_name_fajr
            PrayerName.Sunrise -> Res.string.prayer_name_sunrise
            PrayerName.Dhuhr -> Res.string.prayer_name_dhuhr
            PrayerName.Asr -> Res.string.prayer_name_asr
            PrayerName.Maghrib -> Res.string.prayer_name_maghrib
            PrayerName.Isha -> Res.string.prayer_name_isha
        },
    )

    private fun localizedCity(settings: PrayerSettings, language: String): String {
        val preset = EgyptAndArabCities.findById(settings.cityId)
        val isArabic = language.lowercase().startsWith("ar")
        return when {
            preset != null -> if (isArabic) preset.nameAr else preset.nameEn
            settings.customName.isNotBlank() -> settings.customName
            else -> ""
        }
    }

    private suspend fun formatTime(time: LocalTime): String {
        val h12 = (time.hour % 12).let { if (it == 0) 12 else it }
        val min = if (time.minute < 10) text.number(0) + text.number(time.minute.toLong()) else text.number(time.minute.toLong())
        return "${text.number(h12.toLong())}:$min"
    }

    companion object {
        const val OWNER = "prayer"
        private const val PRE_PREFIX = "pre_"
        private const val HORIZON_DAYS = 14

        fun prayerOf(id: ReminderId): PrayerName? {
            val raw = id.ruleKey.substringAfter(':').removePrefix(PRE_PREFIX)
            return PrayerName.entries.firstOrNull { it.name == raw }
        }
    }
}
