plugins {
    id("daylo.feature.presentation")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.water.domain)
            implementation(projects.core.reminders)
        }
    }
}
