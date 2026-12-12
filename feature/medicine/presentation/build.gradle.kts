plugins {
    id("daylo.feature.presentation")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.medicine.domain)
            implementation(projects.core.reminders)
        }
    }
}
