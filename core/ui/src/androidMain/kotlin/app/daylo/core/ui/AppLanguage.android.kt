package app.daylo.core.ui

import android.content.res.Resources
import java.util.Locale

/** The phone's own language, read from the system so an earlier app choice can't hide it. */
internal val systemLocale: Locale get() = Resources.getSystem().configuration.locales[0] ?: Locale.getDefault()

internal actual fun useAppLanguage(tag: String?): String {
    val locale = tag?.let(Locale::forLanguageTag) ?: systemLocale
    if (Locale.getDefault() != locale) Locale.setDefault(locale)
    return locale.toLanguageTag()
}
