package app.daylo.core.reminders.di

import app.daylo.core.reminders.AlarmAudioControl
import app.daylo.core.reminders.AlarmAudioStatus
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformRemindersModule: Module = module {
    single<AlarmAudioControl> {
        object : AlarmAudioControl {
            override fun status() = AlarmAudioStatus(
                alarmVolumePercent = 100,
                isRingerSilent = false,
                notificationsAllowed = true,
                canScheduleExactAlarms = true,
            )

            override fun showAlarmVolumeUi() = Unit

            override fun stopActiveAlarm() = Unit
        }
    }
}
