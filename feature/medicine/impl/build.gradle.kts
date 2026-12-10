plugins {
    id("daylo.feature")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.feature.medicine.api)
            implementation(projects.core.database)
            implementation(projects.core.reminders)
        }
    }
}
