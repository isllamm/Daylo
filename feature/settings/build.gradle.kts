plugins {
    id("daylo.feature")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.reminders)
            implementation(projects.core.backup)
            implementation(projects.core.lock)
        }
    }
}
