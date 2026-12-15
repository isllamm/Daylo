package app.daylo.feature.prayer.presentation

import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.prayer.domain.model.PrayerAlertMode
import app.daylo.feature.prayer.presentation.resources.Res
import app.daylo.feature.prayer.presentation.resources.prayer_mode_bypass
import app.daylo.feature.prayer.presentation.resources.prayer_mode_bypass_short
import app.daylo.feature.prayer.presentation.resources.prayer_mode_normal
import app.daylo.feature.prayer.presentation.resources.prayer_mode_off
import app.daylo.feature.prayer.presentation.resources.prayer_name_asr
import app.daylo.feature.prayer.presentation.resources.prayer_name_dhuhr
import app.daylo.feature.prayer.presentation.resources.prayer_name_fajr
import app.daylo.feature.prayer.presentation.resources.prayer_name_isha
import app.daylo.feature.prayer.presentation.resources.prayer_name_maghrib
import app.daylo.feature.prayer.presentation.resources.prayer_name_sunrise
import org.jetbrains.compose.resources.StringResource

internal fun PrayerName.titleRes(): StringResource = when (this) {
    PrayerName.Fajr -> Res.string.prayer_name_fajr
    PrayerName.Sunrise -> Res.string.prayer_name_sunrise
    PrayerName.Dhuhr -> Res.string.prayer_name_dhuhr
    PrayerName.Asr -> Res.string.prayer_name_asr
    PrayerName.Maghrib -> Res.string.prayer_name_maghrib
    PrayerName.Isha -> Res.string.prayer_name_isha
}

internal fun PrayerAlertMode.labelRes(short: Boolean = false): StringResource = when (this) {
    PrayerAlertMode.AlarmBypassSilent -> if (short) Res.string.prayer_mode_bypass_short else Res.string.prayer_mode_bypass
    PrayerAlertMode.Normal -> Res.string.prayer_mode_normal
    PrayerAlertMode.Off -> Res.string.prayer_mode_off
}

internal fun ((Long) -> String).padTwo(value: Int): String =
    if (value in 0..9) this(0) + this(value.toLong()) else this(value.toLong())
