package app.daylo.core.designsystem.component

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * How components write numbers, so Arabic gets Arabic-Indic digits (١٢٣).
 * The app shell provides the real formatter; the default is plain digits (tests, previews).
 */
val LocalDayloNumbers = staticCompositionLocalOf<(Long) -> String> { { it.toString() } }

/** Two digits, as minutes are written: 5 becomes "05" (or "٠٥"). */
internal fun ((Long) -> String).twoDigits(value: Int): String =
    if (value in 0..9) this(0) + this(value.toLong()) else this(value.toLong())
