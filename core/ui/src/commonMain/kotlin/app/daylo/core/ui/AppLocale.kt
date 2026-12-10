package app.daylo.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue

/**
 * The app's language, which can differ from the phone's (Settings > Language).
 * Pattern from the Compose Multiplatform resources docs: each platform swaps its locale here.
 */
expect object LocalAppLocale {
    val current: String @Composable get

    @Composable
    infix fun provides(value: String?): ProvidedValue<*>
}

/** True for right-to-left languages. Daylo only ships Arabic as one. */
fun isRtlLanguage(languageTag: String): Boolean = isArabic(languageTag)

internal fun isArabic(languageTag: String): Boolean =
    languageTag.substringBefore('-').substringBefore('_').lowercase() == "ar"
