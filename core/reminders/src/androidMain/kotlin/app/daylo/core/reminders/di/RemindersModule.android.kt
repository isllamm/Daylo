package app.daylo.core.reminders.di

import app.daylo.core.reminders.AlarmAudioControl
import app.daylo.core.reminders.BatteryOptimization
import app.daylo.core.reminders.NotificationAccess
import app.daylo.core.reminders.ReminderScheduler
import app.daylo.core.reminders.android.AndroidAlarmAudioControl
import app.daylo.core.reminders.android.AndroidBatteryOptimization
import app.daylo.core.reminders.android.AndroidNotificationAccess
import app.daylo.core.reminders.android.AndroidReminderScheduler
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformRemindersModule: Module = module {
    single<NotificationAccess> { AndroidNotificationAccess(androidContext()) }
    single<BatteryOptimization> { AndroidBatteryOptimization(androidContext()) }
    single<ReminderScheduler> { AndroidReminderScheduler(androidContext()) }
    single<AlarmAudioControl> { AndroidAlarmAudioControl(androidContext()) }
}
