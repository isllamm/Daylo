plugins {
    id("daylo.feature")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // Only the small api modules: Today never sees how medicine or water work inside.
            implementation(projects.feature.medicine.api)
            implementation(projects.feature.water.api)
            implementation(projects.core.reminders)
        }
    }
}
