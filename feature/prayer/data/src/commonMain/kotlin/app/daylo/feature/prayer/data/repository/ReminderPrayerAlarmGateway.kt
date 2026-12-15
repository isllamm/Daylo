package app.daylo.feature.prayer.data.repository

import app.daylo.core.common.AppClock
import app.daylo.core.common.localNow
import app.daylo.core.reminders.AlarmAudioControl
import app.daylo.core.reminders.Attempt
import app.daylo.core.reminders.PlannedReminder
import app.daylo.core.reminders.ReminderAction
import app.daylo.core.reminders.ReminderButton
import app.daylo.core.reminders.ReminderChannel
import app.daylo.core.reminders.ReminderEngine
import app.daylo.core.reminders.ReminderId
import app.daylo.core.reminders.ReminderSound
import app.daylo.core.reminders.ReminderText
import app.daylo.feature.prayer.domain.model.PrayerAlarmDeviceStatus
import app.daylo.feature.prayer.domain.model.PrayerSoundChoice
import app.daylo.feature.prayer.domain.repository.PrayerAlarmGateway

class ReminderPrayerAlarmGateway(
    private val alarmAudio: AlarmAudioControl,
    private val reminderEngine: ReminderEngine,
    private val clock: AppClock,
) : PrayerAlarmGateway {

    override fun status(): PrayerAlarmDeviceStatus {
        val current = alarmAudio.status()
        return PrayerAlarmDeviceStatus(
            alarmVolumePercent = current.alarmVolumePercent,
            isRingerSilent = current.isRingerSilent,
            notificationsAllowed = current.notificationsAllowed,
            canScheduleExactAlarms = current.canScheduleExactAlarms,
        )
    }

    override fun showAlarmVolumeUi() = alarmAudio.showAlarmVolumeUi()

    override suspend fun testTakbeerAlert(
        title: String,
        body: String,
        stopLabel: String,
        sound: PrayerSoundChoice,
    ) {
        val now = clock.now()
        val local = clock.localNow()
        val mappedSound = when (sound) {
            PrayerSoundChoice.Takbeer -> ReminderSound.Takbeer
            PrayerSoundChoice.SystemAlarm -> ReminderSound.SystemAlarm
        }
        reminderEngine.showNow(
            PlannedReminder(
                id = ReminderId("prayer:test", local, Attempt.First),
                channel = ReminderChannel.PrayerAlert,
                at = now,
                local = local,
                text = ReminderText(title = title, body = body),
                buttons = listOf(ReminderButton(ReminderAction.Stop, stopLabel)),
                sound = mappedSound,
            ),
        )
    }

    override fun stopActiveAlarm() = alarmAudio.stopActiveAlarm()
}
