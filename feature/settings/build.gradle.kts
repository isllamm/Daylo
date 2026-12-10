plugins {
    id("daylo.feature")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.reminders)
        }
    }
}
