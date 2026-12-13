package app.daylo.feature.settings.domain.model

enum class AiModelChoice {
    Lite,
    Hydrogen,
}

enum class AiPrivacyScope {
    Medicine,
    Water,
    Workout,
    Expenses,
    Bills,
    Savings,
    Reading,
    Notes,
}

data class AiSettingsSnapshot(
    val enabled: Boolean = false,
    val hasApiKey: Boolean = false,
    val keyHint: String? = null,
    val model: AiModelChoice = AiModelChoice.Lite,
    val allowedScopes: Set<AiPrivacyScope> = AiPrivacyScope.entries.toSet(),
)

enum class AiTestOutcome {
    Connected,
    MissingKey,
    InvalidKey,
    RateLimited,
    TimedOut,
    Offline,
    Failed,
}
