plugins {
    id("daylo.feature.data")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.settings.domain)
            implementation(projects.core.ai)
            implementation(projects.core.backup)
            implementation(projects.core.datastore)
            implementation(projects.core.lock)
            implementation(projects.core.reminders)
        }
    }
}
