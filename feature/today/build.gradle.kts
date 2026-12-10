plugins {
    id("daylo.feature")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // Only the small api modules: Today never sees how the other features work inside.
            implementation(projects.feature.medicine.api)
            implementation(projects.feature.water.api)
            implementation(projects.feature.expenses.api)
            implementation(projects.feature.bills.api)
            implementation(projects.feature.reading.api)
            implementation(projects.core.reminders)
        }
    }
}
