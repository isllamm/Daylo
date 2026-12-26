package app.daylo.feature.prayer.domain.usecase

import app.daylo.core.common.AppClock
import app.daylo.feature.prayer.api.PrayerDaySummary
import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.prayer.domain.model.AdhkarCollection
import app.daylo.feature.prayer.domain.model.AdhkarDayProgress
import app.daylo.feature.prayer.domain.model.AsrMethod
import app.daylo.feature.prayer.domain.model.CalculationMethod
import app.daylo.feature.prayer.domain.model.CityPreset
import app.daylo.feature.prayer.domain.model.PrayerAlarmDeviceStatus
import app.daylo.feature.prayer.domain.model.PrayerAlertMode
import app.daylo.feature.prayer.domain.model.PrayerSettings
import app.daylo.feature.prayer.domain.model.PrayerSoundChoice
import app.daylo.feature.prayer.domain.repository.AdhkarProgressRepository
import app.daylo.feature.prayer.domain.repository.PrayerAlarmGateway
import app.daylo.feature.prayer.domain.repository.PrayerLogRepository
import app.daylo.feature.prayer.domain.repository.PrayerSettingsRepository
import app.daylo.feature.prayer.domain.rules.EgyptAndArabCities
import app.daylo.feature.prayer.domain.rules.PrayerTimeCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalDate

class ObservePrayerDayUseCase(
    private val settingsRepo: PrayerSettingsRepository,
    private val logRepo: PrayerLogRepository,
    private val clock: AppClock,
) {
    operator fun invoke(date: LocalDate): Flow<PrayerDaySummary> =
        combine(settingsRepo.settings, logRepo.observePrayed(date)) { settings, prayed ->
            PrayerTimeCalculator.buildSummary(
                date = date,
                now = clock.now(),
                zone = clock.timeZone(),
                settings = settings,
                prayedSet = prayed,
            )
        }
}

class ObservePrayerSettingsUseCase(private val settingsRepo: PrayerSettingsRepository) {
    operator fun invoke(): Flow<PrayerSettings> = settingsRepo.settings
}

class SelectPrayerCityUseCase(private val settingsRepo: PrayerSettingsRepository) {
    suspend operator fun invoke(city: CityPreset) {
        settingsRepo.update {
            it.copy(
                cityId = city.id,
                customName = "",
                latitude = city.latitude,
                longitude = city.longitude,
                method = city.defaultMethod,
            )
        }
    }
}

class SetCustomLocationUseCase(private val settingsRepo: PrayerSettingsRepository) {
    suspend operator fun invoke(latitude: Double, longitude: Double, name: String) {
        settingsRepo.update {
            it.copy(
                cityId = EgyptAndArabCities.CUSTOM_ID,
                customName = name.trim().take(60),
                latitude = latitude.coerceIn(-65.0, 65.0),
                longitude = longitude.coerceIn(-180.0, 180.0),
            )
        }
    }
}

class SetCalculationMethodUseCase(private val settingsRepo: PrayerSettingsRepository) {
    suspend operator fun invoke(method: CalculationMethod) {
        settingsRepo.update { it.copy(method = method) }
    }
}

class SetAsrMethodUseCase(private val settingsRepo: PrayerSettingsRepository) {
    suspend operator fun invoke(asrMethod: AsrMethod) {
        settingsRepo.update { it.copy(asrMethod = asrMethod) }
    }
}

class SetPrayerSoundUseCase(private val settingsRepo: PrayerSettingsRepository) {
    suspend operator fun invoke(sound: PrayerSoundChoice) {
        settingsRepo.update { it.copy(sound = sound) }
    }
}

class SetPreReminderMinutesUseCase(private val settingsRepo: PrayerSettingsRepository) {
    suspend operator fun invoke(minutes: Int) {
        val valid = minutes.takeIf { it in ALLOWED_PRE_MINUTES } ?: 0
        settingsRepo.update { it.copy(preReminderMinutes = valid) }
    }

    companion object {
        val ALLOWED_PRE_MINUTES = listOf(0, 5, 10, 15)
    }
}

class SetPrayerAlertModeUseCase(private val settingsRepo: PrayerSettingsRepository) {
    suspend operator fun invoke(prayer: PrayerName, mode: PrayerAlertMode) {
        settingsRepo.update { current ->
            current.copy(alertModes = current.alertModes + (prayer to mode))
        }
    }
}

class SetPrayerMinuteOffsetUseCase(private val settingsRepo: PrayerSettingsRepository) {
    suspend operator fun invoke(prayer: PrayerName, offsetMinutes: Int) {
        val clamped = offsetMinutes.coerceIn(-30, 30)
        settingsRepo.update { current ->
            val next = if (clamped == 0) current.minuteOffsets - prayer else current.minuteOffsets + (prayer to clamped)
            current.copy(minuteOffsets = next)
        }
    }
}

class TogglePrayerPrayedUseCase(private val logRepo: PrayerLogRepository) {
    suspend operator fun invoke(date: LocalDate, prayer: PrayerName, prayed: Boolean) {
        if (!prayer.isObligatory) return
        logRepo.setPrayed(date, prayer, prayed)
    }
}

class GetPrayerAlarmStatusUseCase(private val gateway: PrayerAlarmGateway) {
    operator fun invoke(): PrayerAlarmDeviceStatus = gateway.status()
}

class ShowAlarmVolumeSliderUseCase(private val gateway: PrayerAlarmGateway) {
    operator fun invoke() = gateway.showAlarmVolumeUi()
}

class TestPrayerAlertUseCase(private val gateway: PrayerAlarmGateway) {
    suspend operator fun invoke(
        title: String,
        body: String,
        stopLabel: String,
        sound: PrayerSoundChoice,
    ) = gateway.testTakbeerAlert(title = title, body = body, stopLabel = stopLabel, sound = sound)
}

class StopPrayerAlarmUseCase(private val gateway: PrayerAlarmGateway) {
    operator fun invoke() = gateway.stopActiveAlarm()
}

class ObserveAdhkarProgressUseCase(private val repo: AdhkarProgressRepository) {
    operator fun invoke(date: LocalDate): Flow<AdhkarDayProgress> = repo.observeProgress(date)
}

class CompleteAdhkarUseCase(private val repo: AdhkarProgressRepository) {
    suspend operator fun invoke(date: LocalDate, collection: AdhkarCollection, prayer: PrayerName? = null) {
        if (collection == AdhkarCollection.PostPrayer && (prayer == null || !prayer.isObligatory)) return
        repo.markCompleted(date, collection, prayer)
    }
}

class ReopenAdhkarUseCase(private val repo: AdhkarProgressRepository) {
    suspend operator fun invoke(date: LocalDate, collection: AdhkarCollection, prayer: PrayerName? = null) {
        repo.clearCompleted(date, collection, prayer)
    }
}
