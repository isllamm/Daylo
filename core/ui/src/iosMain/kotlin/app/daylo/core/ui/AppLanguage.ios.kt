package app.daylo.core.ui

import platform.Foundation.NSLocale
import platform.Foundation.NSUserDefaults
import platform.Foundation.preferredLanguages

private const val LANGUAGES_KEY = "AppleLanguages"

internal actual fun useAppLanguage(tag: String?): String {
    val defaults = NSUserDefaults.standardUserDefaults
    if (tag == null) defaults.removeObjectForKey(LANGUAGES_KEY) else defaults.setObject(listOf(tag), LANGUAGES_KEY)
    return tag ?: (NSLocale.preferredLanguages.firstOrNull() as? String ?: "en")
}
