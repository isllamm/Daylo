package app.daylo.core.ui

import app.daylo.core.common.Money
import app.daylo.core.common.settings.SettingsRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString

/**
 * Text outside a screen (notifications), in the app's language, also when no screen is open.
 * Compose resources follow the platform's language, so this points it at the app's language first,
 * the same way [LocalAppLocale] does for screens.
 */
@Inject
@SingleIn(AppScope::class)
class AppText(private val settings: SettingsRepository) {
    /** Returns the language tag to give [DayloFormat]. */
    suspend fun languageTag(): String = useAppLanguage(settings.settings.first().language.tag)

    suspend fun get(resource: StringResource, vararg args: Any): String {
        languageTag()
        return getString(resource, *args)
    }

    suspend fun plural(resource: PluralStringResource, quantity: Int, vararg args: Any): String {
        languageTag()
        return getPluralString(resource, quantity, *args)
    }

    suspend fun number(value: Long): String = DayloFormat.number(value, languageTag())

    suspend fun money(amount: Money, showPiasters: Boolean = amount.piasters % 100 != 0L): String =
        DayloFormat.money(amount, languageTag(), showPiasters)
}

/** Makes the platform's default language [tag] (or the phone's language when null) and returns the tag in use. */
internal expect fun useAppLanguage(tag: String?): String
