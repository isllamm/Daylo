package app.daylo.core.reminders.di

import app.daylo.core.reminders.AlarmAudioControl
import app.daylo.core.reminders.BatteryOptimization
import app.daylo.core.reminders.NotificationAccess
import app.daylo.core.reminders.ReminderScheduler
import app.daylo.core.reminders.ios.IosAlarmAudioControl
import app.daylo.core.reminders.ios.IosBatteryOptimization
import app.daylo.core.reminders.ios.IosNotificationAccess
import app.daylo.core.reminders.ios.IosReminderScheduler
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformRemindersModule: Module = module {
    single<NotificationAccess> { IosNotificationAccess() }
    factory<BatteryOptimization> { IosBatteryOptimization() }
    single<ReminderScheduler> { IosReminderScheduler() }
    single<AlarmAudioControl> { IosAlarmAudioControl(get()) }
}
