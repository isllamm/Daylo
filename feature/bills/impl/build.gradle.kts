plugins {
    id("daylo.feature")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.feature.bills.api)
            // Mark paid writes an expense through the expenses api.
            implementation(projects.feature.expenses.api)
            implementation(projects.core.database)
            implementation(projects.core.reminders)
        }
    }
}
