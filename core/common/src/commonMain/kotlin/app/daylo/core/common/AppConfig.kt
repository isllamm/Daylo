package app.daylo.core.common

import kotlinx.datetime.DayOfWeek

/** Fixed app choices. Change them here only. */
object AppConfig {
    const val CURRENCY_CODE: String = "EGP"
    val weightUnit: WeightUnit = WeightUnit.Kilogram
    val volumeUnit: VolumeUnit = VolumeUnit.Milliliter
    val firstDayOfWeek: DayOfWeek = DayOfWeek.SUNDAY
}

enum class WeightUnit { Kilogram }

enum class VolumeUnit { Milliliter }
