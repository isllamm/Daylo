plugins {
    id("daylo.feature.presentation")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.bills.domain)
            implementation(projects.core.reminders)
        }
    }
}
