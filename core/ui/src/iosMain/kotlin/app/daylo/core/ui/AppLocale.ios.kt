package app.daylo.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.staticCompositionLocalOf

actual object LocalAppLocale {
    private val local = staticCompositionLocalOf { "en" }

    actual val current: String
        @Composable get() = local.current

    /** Sets "AppleLanguages" (or removes it to follow the phone), which Compose resources read. */
    @Composable
    actual infix fun provides(value: String?): ProvidedValue<*> = local.provides(useAppLanguage(value))
}
