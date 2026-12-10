package app.daylo.core.ui

import java.util.Locale

/** JVM is only used for tests. */
internal actual fun useAppLanguage(tag: String?): String {
    tag?.let { Locale.setDefault(Locale.forLanguageTag(it)) }
    return Locale.getDefault().toLanguageTag()
}
