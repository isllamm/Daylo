package app.daylo.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

/** JVM is only used for tests; it keeps the chosen tag in a composition local. */
actual object LocalAppLocale {
    private val local = staticCompositionLocalOf { Locale.getDefault().toLanguageTag() }

    actual val current: String
        @Composable get() = local.current

    @Composable
    actual infix fun provides(value: String?): ProvidedValue<*> =
        local.provides(value ?: Locale.getDefault().toLanguageTag())
}
