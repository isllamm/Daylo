package app.daylo.feature.water.presentation

import app.daylo.feature.water.domain.model.WaterSettings
import kotlinx.datetime.LocalTime

data class WaterState(
    val loading: Boolean = true,
    val totalMl: Int = 0,
    val goalMl: Int = WaterSettings().goalMl,
    val entries: List<WaterItem> = emptyList(),
    val settings: WaterSettings = WaterSettings(),
) {
    val progress: Float get() = if (goalMl <= 0) 0f else (totalMl.toFloat() / goalMl).coerceIn(0f, 1f)
}

data class WaterItem(val id: Long, val amountMl: Int, val time: LocalTime)

sealed interface WaterIntent {
    data object Refresh : WaterIntent
    data class Add(val amountMl: Int) : WaterIntent
    data class Remove(val id: Long) : WaterIntent
    data object OpenSettings : WaterIntent
}

sealed interface WaterEffect {
    data object OpenSettings : WaterEffect
    data class Added(val amountMl: Int) : WaterEffect
}

data class WaterSettingsState(
    val loading: Boolean = true,
    val settings: WaterSettings = WaterSettings(),
    val expandedTime: WaterTime? = null,
    /** Reminders are on but the phone blocks notifications. */
    val notificationsBlocked: Boolean = false,
)

enum class WaterTime { From, Until }

sealed interface WaterSettingsIntent {
    data class Goal(val ml: Int) : WaterSettingsIntent
    data class Reminders(val on: Boolean) : WaterSettingsIntent
    data class Every(val minutes: Int) : WaterSettingsIntent
    data class Expand(val time: WaterTime?) : WaterSettingsIntent
    data class From(val time: LocalTime) : WaterSettingsIntent
    data class Until(val time: LocalTime) : WaterSettingsIntent
    data object Back : WaterSettingsIntent
}

sealed interface WaterSettingsEffect {
    data object Back : WaterSettingsEffect
}
