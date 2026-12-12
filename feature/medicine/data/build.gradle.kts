plugins {
    id("daylo.feature.data")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.medicine.domain)
            api(projects.feature.medicine.api)
            implementation(projects.core.database)
            implementation(projects.core.reminders)
        }
    }
}
