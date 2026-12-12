plugins {
    id("daylo.feature.presentation")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.settings.domain)
            implementation(projects.core.reminders)
        }
    }
}
